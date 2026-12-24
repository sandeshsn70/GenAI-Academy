package com.genaiacademy.progress;

import com.genaiacademy.common.*;
import com.genaiacademy.quiz.AttemptService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

/** Everything here is limited to the signed-in user: the id never comes from the request. */
@RestController
@RequestMapping("/api/v1/me")
public class MeProgressController {
    private final JdbcClient jdbc;
    private final Users users;
    private final Today today;
    private final ProgressService progress;
    private final AttemptService attempts;

    MeProgressController(JdbcClient jdbc, Users users, Today today, ProgressService progress, AttemptService attempts) {
        this.jdbc = jdbc;
        this.users = users;
        this.today = today;
        this.progress = progress;
        this.attempts = attempts;
    }

    public record Profile(@NotBlank @Size(max = 60) String displayName) {}

    public record Guest(@NotNull @Size(max = 500) List<Long> lessonIds, @NotNull @Size(max = 50) List<UUID> attemptIds) {}

    @GetMapping("/dashboard")
    public Map<String, Object> dashboard(Authentication auth) {
        long u = users.id(auth);
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("displayName", jdbc.sql("select display_name from users where id = :u").param("u", u)
                .query(String.class).single());
        out.put("xp", progress.xp(u));
        out.put("streak", progress.streak(u));
        out.put("achievements", Db.camel(jdbc.sql("""
                select a.title from user_achievements ua join achievements a on a.code = ua.code
                where ua.user_id = :u order by a.metric, a.threshold""").param("u", u).query().listOfRows()));
        out.put("courses", Db.camel(jdbc.sql("""
                select c.slug, c.title,
                  (select count(*) from public_lessons p where p.course_id = c.id and p.publish_date <= :today) as total,
                  (select count(*) from public_lessons p join lesson_progress lp on lp.lesson_id = p.id
                    where p.course_id = c.id and lp.user_id = :u) as done
                from enrollments e join courses c on c.id = e.course_id
                where e.user_id = :u and c.status = 'PUBLISHED' order by c.position""")
                .param("u", u).param("today", today.get()).query().listOfRows()));
        out.put("bookmarks", Db.camel(jdbc.sql("""
                select p.id, p.title from bookmarks b join public_lessons p on p.id = b.lesson_id
                where b.user_id = :u and p.publish_date <= :today order by p.id desc limit 50""")
                .param("u", u).param("today", today.get()).query().listOfRows()));
        out.put("attempts", Db.camel(jdbc.sql("""
                select t.id, s.title, s.kind, t.percent, t.passed, t.submitted_at from attempts t
                join assessments s on s.id = t.assessment_id
                where t.user_id = :u and t.submitted_at is not null order by t.submitted_at desc limit 20""")
                .param("u", u).query().listOfRows()));
        out.put("weakTopics", Db.camel(jdbc.sql("""
                select q.topic, count(*) filter (where aq.correct) as correct, count(*) as total
                from attempt_questions aq join attempts t on t.id = aq.attempt_id join questions q on q.id = aq.question_id
                where t.user_id = :u and t.submitted_at is not null
                group by q.topic order by (count(*) filter (where aq.correct))::float / count(*), q.topic limit 8""")
                .param("u", u).query().listOfRows()));
        out.put("flashcards", Db.camel(jdbc.sql("""
                select count(*) as reviewed, count(*) filter (where due_date <= :today) as due,
                  coalesce(sum(reviews), 0) as reviews from flashcard_reviews where user_id = :u""")
                .param("u", u).param("today", today.get()).query().singleRow()));
        return out;
    }

    /** Questions answered wrongly in the latest submitted attempts, for revision. */
    @GetMapping("/mistakes")
    public List<Map<String, Object>> mistakes(Authentication auth) {
        return Db.camel(jdbc.sql("""
                select q.id, q.topic, q.prompt, q.explanation,
                  (select string_agg(o.body, '; ' order by o.position) from answer_options o
                    where o.question_id = q.id and o.correct) as answer
                from questions q where q.id in (
                  select aq.question_id from attempt_questions aq join attempts t on t.id = aq.attempt_id
                  where t.user_id = :u and t.submitted_at is not null and aq.correct = false)
                order by q.topic, q.id limit 100""")
                .param("u", users.id(auth)).query().listOfRows());
    }

    @PutMapping("/profile") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void profile(@Valid @RequestBody Profile body, Authentication auth) {
        jdbc.sql("update users set display_name = :name where id = :u")
                .param("name", body.displayName().trim()).param("u", users.id(auth)).update();
    }

    @PutMapping("/enrollments/{courseId}") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void enroll(@PathVariable long courseId, Authentication auth) {
        jdbc.sql("""
                insert into enrollments (user_id, course_id)
                select :u, id from courses where id = :c and status = 'PUBLISHED' on conflict do nothing""")
                .param("u", users.id(auth)).param("c", courseId).update();
    }

    @GetMapping("/lessons/{id}")
    public Map<String, Object> lessonState(@PathVariable long id, Authentication auth) {
        long u = users.id(auth);
        return Map.of(
                "completed", jdbc.sql("select exists(select 1 from lesson_progress where user_id = :u and lesson_id = :l)")
                        .param("u", u).param("l", id).query(Boolean.class).single(),
                "bookmarked", jdbc.sql("select exists(select 1 from bookmarks where user_id = :u and lesson_id = :l)")
                        .param("u", u).param("l", id).query(Boolean.class).single());
    }

    @PutMapping("/lessons/{id}/complete") @ResponseStatus(HttpStatus.NO_CONTENT) @Transactional
    public void complete(@PathVariable long id, Authentication auth) {
        long u = users.id(auth);
        finish(u, id);
        progress.touch(u);
        progress.achievements(u);
    }

    private void finish(long user, long lesson) {
        int added = jdbc.sql("""
                insert into lesson_progress (user_id, lesson_id)
                select :u, id from public_lessons where id = :l and publish_date <= :today on conflict do nothing""")
                .param("u", user).param("l", lesson).param("today", today.get()).update();
        if (added == 1) progress.award(user, "LESSON", lesson, 10);
    }

    @DeleteMapping("/lessons/{id}/complete") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void uncomplete(@PathVariable long id, Authentication auth) {
        jdbc.sql("delete from lesson_progress where user_id = :u and lesson_id = :l")
                .param("u", users.id(auth)).param("l", id).update();
    }

    @PutMapping("/bookmarks/{lessonId}") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void bookmark(@PathVariable long lessonId, Authentication auth) {
        jdbc.sql("""
                insert into bookmarks (user_id, lesson_id)
                select :u, id from public_lessons where id = :l on conflict do nothing""")
                .param("u", users.id(auth)).param("l", lessonId).update();
    }

    @DeleteMapping("/bookmarks/{lessonId}") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void unbookmark(@PathVariable long lessonId, Authentication auth) {
        jdbc.sql("delete from bookmarks where user_id = :u and lesson_id = :l")
                .param("u", users.id(auth)).param("l", lessonId).update();
    }

    @PostMapping("/guest-progress") @ResponseStatus(HttpStatus.NO_CONTENT) @Transactional
    public void merge(@Valid @RequestBody Guest body, Authentication auth) {
        long u = users.id(auth);
        body.lessonIds().forEach(id -> finish(u, id));
        body.attemptIds().forEach(id -> attempts.claim(id, u));
        progress.achievements(u);
    }

    @GetMapping("/levels")
    public List<Map<String, Object>> levels(Authentication auth) {
        return Db.camel(jdbc.sql("select level_id, stars from level_progress where user_id = :u")
                .param("u", users.id(auth)).query().listOfRows());
    }
}
