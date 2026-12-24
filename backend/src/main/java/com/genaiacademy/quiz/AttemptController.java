package com.genaiacademy.quiz;

import com.genaiacademy.common.Users;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1")
public class AttemptController {
    private final AttemptService service;
    private final Users users;
    private final JdbcClient jdbc;

    AttemptController(AttemptService service, Users users, JdbcClient jdbc) {
        this.service = service;
        this.users = users;
        this.jdbc = jdbc;
    }

    public record Answer(List<Long> selected, boolean marked) {}

    @PostMapping("/assessments/{id}/attempts") @ResponseStatus(HttpStatus.CREATED)
    Map<String, Object> start(@PathVariable long id, Authentication auth) {
        return Map.of("id", service.start(id, users.id(auth), Users.isAdmin(auth)));
    }

    @GetMapping("/attempts/{id}")
    Map<String, Object> view(@PathVariable UUID id, Authentication auth) {
        return service.view(id, users.id(auth));
    }

    @PutMapping("/attempts/{id}/answers/{questionId}") @ResponseStatus(HttpStatus.NO_CONTENT)
    void answer(@PathVariable UUID id, @PathVariable long questionId, @RequestBody Answer body, Authentication auth) {
        service.answer(id, questionId, users.id(auth), body.selected(), body.marked());
    }

    @PostMapping("/attempts/{id}/answers/{questionId}/check")
    Map<String, Object> check(@PathVariable UUID id, @PathVariable long questionId, @RequestBody Answer body,
                              Authentication auth) {
        service.check(id, questionId, users.id(auth), body.selected());
        return service.view(id, users.id(auth));
    }

    @PostMapping("/attempts/{id}/submit")
    Map<String, Object> submit(@PathVariable UUID id, Authentication auth) {
        service.submit(id, users.id(auth));
        return service.view(id, users.id(auth));
    }

    /** Grades timed attempts whose browser never came back. */
    @Scheduled(fixedDelay = 60_000)
    void closeExpired() {
        jdbc.sql("select id from attempts where submitted_at is null and deadline < :cutoff limit 200")
                .param("cutoff", Timestamp.from(Instant.now().minusSeconds(10)))
                .query(UUID.class).list().forEach(service::finalizeAttempt);
    }

    @Scheduled(cron = "0 30 3 * * *")
    void removeOldGuestAttempts() {
        jdbc.sql("delete from attempts where user_id is null and started_at < :cutoff")
                .param("cutoff", Timestamp.from(Instant.now().minusSeconds(7 * 86_400))).update();
    }
}
