package com.genaiacademy.common;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;

/** Maps a signed-in identity to a local user row, creating it on first use. */
@Component
public class Users {
    private final JdbcClient jdbc;

    Users(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /** Null for guests. */
    public Long id(Authentication auth) {
        if (auth == null) return null;
        String subject = auth.getName();
        return jdbc.sql("""
                insert into users (subject, display_name) values (:subject, :name)
                on conflict (subject) do update set subject = excluded.subject returning id""")
                .param("subject", subject)
                .param("name", subject.length() > 20 ? "Learner " + subject.substring(0, 6) : subject)
                .query(Long.class).single();
    }

    public static boolean isAdmin(Authentication auth) {
        return auth != null && auth.getAuthorities().stream().anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()));
    }
}
