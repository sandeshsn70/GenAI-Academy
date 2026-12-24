package com.genaiacademy.auth;

import java.util.List;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class MeController {
    public record Me(String name, List<String> roles) {}

    @GetMapping("/api/v1/me")
    Me me(Authentication auth) {
        return new Me(auth.getName(), auth.getAuthorities().stream().map(GrantedAuthority::getAuthority).toList());
    }
}
