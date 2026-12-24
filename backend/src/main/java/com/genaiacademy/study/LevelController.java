package com.genaiacademy.study;

import com.genaiacademy.common.*;
import com.genaiacademy.progress.ProgressService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1")
public class LevelController {
    private final JdbcClient jdbc;
    private final Today today;
    private final Users users;
    private final ProgressService progress;

    LevelController(JdbcClient jdbc, Today today, Users users, ProgressService progress) {
        this.jdbc = jdbc;
        this.today = today;
        this.users = users;
        this.progress = progress;
    }

    public record Input(@Min(0) int number, @NotBlank @Size(max = 160) String title,
                        @NotNull @Size(max = 100_000) String theory, Long lessonId, Long assessmentId,
                        @Min(0) @Max(100) int passPercent, @Min(0) @Max(10_000) int xpReward,
                        @NotNull @Pattern(regexp = "DRAFT|PUBLISHED") String status) {}

    @GetMapping("/levels")
    public List<Map<String, Object>> levels() {
        return Db.camel(jdbc.sql("""
                select l.id, l.number, l.title, l.pass_percent, l.xp_reward, l.assessment_id,
                  (select count(*) from challenges c where c.level_id = l.id and c.status = 'PUBLISHED') as challenges
                from levels l where l.status = 'PUBLISHED' order by l.number""").query().listOfRows());
    }

    @GetMapping("/levels/{id}")
    public Map<String, Object> level(@PathVariable long id, Authentication auth) {
        var level = Db.first(jdbc.sql("""
                select l.id, l.number, l.title, l.theory, l.pass_percent, l.xp_reward, l.assessment_id,
                  (select p.id from public_lessons p where p.id = l.lesson_id and p.publish_date <= :today) as lesson_id
                from levels l where l.id = :id and (l.status = 'PUBLISHED' or :admin)""")
                .param("id", id).param("today", today.get()).param("admin", Users.isAdmin(auth))
                .query().listOfRows(), "Level");
        level.put("challenges", Db.camel(jdbc.sql("""
                select id, title, difficulty from challenges where level_id = :id and status = 'PUBLISHED' order by id""")
                .param("id", id).query().listOfRows()));
        return level;
    }

    /** Only for levels that have nothing to grade. */
    @PostMapping("/me/levels/{id}/complete") @ResponseStatus(HttpStatus.NO_CONTENT) @Transactional
    public void complete(@PathVariable long id, Authentication auth) {
        long u = users.id(auth);
        var level = Db.first(jdbc.sql("""
                select xp_reward, assessment_id, (select count(*) from challenges c
                  where c.level_id = l.id and c.status = 'PUBLISHED') as challenges
                from levels l where l.id = :id and l.status = 'PUBLISHED'""")
                .param("id", id).query().listOfRows(), "Level");
        if (level.get("assessmentId") != null || Db.num(level.get("challenges")) > 0)
            throw ApiException.badRequest("Pass the quiz and solve the challenges to complete this level");
        progress.complete(u, id, 3, (int) Db.num(level.get("xpReward")));
        progress.touch(u);
        progress.achievements(u);
    }

    @GetMapping("/admin/levels")
    public List<Map<String, Object>> adminLevels() {
        return Db.camel(jdbc.sql("select * from levels order by number").query().listOfRows());
    }

    @GetMapping("/admin/levels/{id}")
    public Map<String, Object> get(@PathVariable long id) {
        return Db.first(jdbc.sql("select * from levels where id = :id").param("id", id).query().listOfRows(), "Level");
    }

    @PostMapping("/admin/levels") @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Object> create(@Valid @RequestBody Input in) {
        return Map.of("id", save(null, in));
    }

    @PutMapping("/admin/levels/{id}")
    public Map<String, Object> update(@PathVariable long id, @Valid @RequestBody Input in) {
        return Map.of("id", save(id, in));
    }

    @DeleteMapping("/admin/levels/{id}") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable long id) {
        jdbc.sql("delete from levels where id = :id").param("id", id).update();
    }

    private long save(Long id, Input in) {
        String sql = id == null ? """
                insert into levels (number, title, theory, lesson_id, assessment_id, pass_percent, xp_reward, status)
                values (:number, :title, :theory, :lesson, :assessment, :pass, :xp, :status) returning id""" : """
                update levels set number = :number, title = :title, theory = :theory, lesson_id = :lesson,
                  assessment_id = :assessment, pass_percent = :pass, xp_reward = :xp, status = :status
                where id = :id returning id""";
        var statement = jdbc.sql(sql).param("number", in.number()).param("title", in.title())
                .param("theory", in.theory()).param("lesson", in.lessonId()).param("assessment", in.assessmentId())
                .param("pass", in.passPercent()).param("xp", in.xpReward()).param("status", in.status());
        if (id != null) statement = statement.param("id", id);
        return statement.query(Long.class).optional().orElseThrow(() -> ApiException.notFound("Level"));
    }
}
