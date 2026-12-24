package com.genaiacademy.config;

import java.util.ArrayList;
import java.util.List;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

@Configuration
public class SecurityConfig {

    @Bean
    SecurityFilterChain filterChain(HttpSecurity http, AppProperties props) throws Exception {
        // No "WWW-Authenticate: Basic" header, so the browser never caches credentials by itself.
        AuthenticationEntryPoint unauthorized = (req, res, ex) -> {
            res.setStatus(401);
            res.setContentType("application/problem+json");
            res.getWriter().write("{\"status\":401,\"detail\":\"Sign in required\"}");
        };
        // CSRF is off because authentication uses only the Authorization header: no cookies.
        http.csrf(c -> c.disable())
            .cors(Customizer.withDefaults())
            .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            // The content controller sets its own CSP frame-ancestors.
            .headers(h -> h.frameOptions(f -> f.disable()))
            .authorizeHttpRequests(a -> a
                .requestMatchers("/api/v1/admin/**").hasRole("ADMIN")
                .requestMatchers("/api/v1/me", "/api/v1/me/**").authenticated()
                .requestMatchers(HttpMethod.POST, "/api/v1/challenges/*/submissions").authenticated()
                .requestMatchers(HttpMethod.GET, "/api/v1/courses/**", "/api/v1/lessons/**", "/api/v1/assessments/**",
                        "/api/v1/questions/**", "/api/v1/decks/**", "/api/v1/levels/**", "/api/v1/challenges/**",
                        "/content/**", "/actuator/health").permitAll()
                .requestMatchers(HttpMethod.POST, "/api/v1/assessments/*/attempts", "/api/v1/questions/*/check").permitAll()
                // The unguessable attempt id is the guest's key; owned attempts are checked in AttemptService.
                .requestMatchers("/api/v1/attempts/**").permitAll()
                .requestMatchers("/error").permitAll()
                .anyRequest().denyAll())
            .exceptionHandling(e -> e.authenticationEntryPoint(unauthorized));

        if ("cognito".equals(props.auth().mode())) {
            var converter = new JwtAuthenticationConverter();
            converter.setJwtGrantedAuthoritiesConverter(SecurityConfig::cognitoRoles);
            http.oauth2ResourceServer(o -> o.authenticationEntryPoint(unauthorized)
                    .jwt(j -> j.decoder(cognitoDecoder(props)).jwtAuthenticationConverter(converter)));
        } else {
            http.httpBasic(b -> b.authenticationEntryPoint(unauthorized));
        }
        return http.build();
    }

    static java.util.Collection<GrantedAuthority> cognitoRoles(Jwt jwt) {
        List<GrantedAuthority> roles = new ArrayList<>();
        roles.add(new SimpleGrantedAuthority("ROLE_STUDENT"));
        List<String> groups = jwt.getClaimAsStringList("cognito:groups");
        if (groups != null && groups.contains("admin")) roles.add(new SimpleGrantedAuthority("ROLE_ADMIN"));
        return roles;
    }

    private static JwtDecoder cognitoDecoder(AppProperties props) {
        String issuer = props.auth().cognitoIssuer();
        String clientId = props.auth().cognitoClientId();
        if (issuer.isBlank() || clientId.isBlank())
            throw new IllegalStateException("COGNITO_ISSUER and COGNITO_CLIENT_ID are required");
        NimbusJwtDecoder decoder = NimbusJwtDecoder.withJwkSetUri(issuer + "/.well-known/jwks.json").build();
        OAuth2TokenValidator<Jwt> ourClient = jwt ->
                "access".equals(jwt.getClaimAsString("token_use")) && clientId.equals(jwt.getClaimAsString("client_id"))
                        ? OAuth2TokenValidatorResult.success()
                        : OAuth2TokenValidatorResult.failure(new OAuth2Error("invalid_token"));
        decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(
                JwtValidators.createDefaultWithIssuer(issuer), ourClient));
        return decoder;
    }

    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    UserDetailsService users(AppProperties props, PasswordEncoder encoder) {
        if (!"local".equals(props.auth().mode())) return new InMemoryUserDetailsManager();
        var accounts = new InMemoryUserDetailsManager();
        accounts.createUser(account(props.auth().adminUsername(), props.auth().adminPassword(), "ADMIN", encoder));
        String student = props.auth().studentPassword();
        if (student != null && !student.isBlank())
            accounts.createUser(account(props.auth().studentUsername(), student, "STUDENT", encoder));
        return accounts;
    }

    private static UserDetails account(String name, String password, String role, PasswordEncoder encoder) {
        if (password == null || password.length() < 10)
            throw new IllegalStateException("The " + role + " password must be set, at least 10 characters");
        return User.withUsername(name).password(encoder.encode(password)).roles(role).build();
    }

    @Bean
    CorsConfigurationSource corsConfigurationSource(AppProperties props) {
        var cors = new CorsConfiguration();
        cors.setAllowedOrigins(props.corsOrigins());
        cors.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE"));
        cors.setAllowedHeaders(List.of("Authorization", "Content-Type"));
        var source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/api/**", cors);
        return source;
    }
}
