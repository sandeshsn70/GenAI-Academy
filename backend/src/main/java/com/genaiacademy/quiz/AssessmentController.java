package com.genaiacademy.quiz;

import com.genaiacademy.common.ApiException;
import com.genaiacademy.common.Db;
import com.genaiacademy.common.Today;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

/** Quizzes and mock tests. */
@RestController
@RequestMapping("/api/v1")
public class AssessmentController {
    private final JdbcClient jdbc;
    private final Today today;
    private final QuestionService questions;

    AssessmentController(JdbcClient jdbc, Today today, QuestionService questions) {
        this.jdbc = jdbc;
        this.today = today;
        this.questions = questions;
    }

    public record Section(@NotBlank @Size(max = 100) String title, @NotEmpty List<Long> questionIds) {}

    public record Input(
            @NotNull @Pattern(regexp = "QUIZ|MOCK") String kind, @NotBlank @Size(max = 160) String title,
            @NotNull @Size(max = 2000) String description, @NotNull @Pattern(regexp = "GENERAL|CAPGEMINI") String area,
            @NotNull @Pattern(regexp = "BEGINNER|EASY|MEDIUM|HARD|ADVANCED") String difficulty,
            @NotNull @Pattern(regexp = "DRAFT|PUBLISHED") String status,
            @Min(1) @Max(600) Integer durationMinutes, @NotNull @DecimalMin("0.01") BigDecimal marksPerQuestion,
            @NotNull @DecimalMin("0") BigDecimal negativeMarks, @Min(0) @Max(100) int passPercent,
            boolean randomize, Instant startsAt, Instant endsAt, @NotEmpty List<@Valid Section> sections) {}

    @GetMapping("/assessments")
    public List<Map<String, Object>> list(@RequestParam(defaultValue = "") String kind,
                                   @RequestParam(defaultValue = "") String area,
                                   @RequestParam(defaultValue = "0") int page) {
        return Db.camel(jdbc.sql("""
                select a.id, a.kind, a.title, a.description, a.area, a.difficulty, a.duration_minutes,
                  a.marks_per_question, a.negative_marks, a.pass_percent, a.starts_at, a.ends_at,
                  (select count(*) from assessment_questions aq join assessment_sections s on s.id = aq.section_id
                    where s.assessment_id = a.id) as question_count
                from assessments a
                where a.lesson_id is null and a.status = 'PUBLISHED'
                  and (:kind = '' or a.kind = :kind) and (:area = '' or a.area = :area)
                order by a.id limit 30 offset :offset""")
                .param("kind", kind).param("area", area).param("offset", Math.max(page, 0) * 30)
                .query().listOfRows());
    }

    /** Quizzes and decks attached to a published lesson. */
    @GetMapping("/lessons/{id}/resources")
    public Map<String, Object> resources(@PathVariable long id) {
        return Map.of(
                "assessments", Db.camel(jdbc.sql("""
                        select a.id, a.title from assessments a join public_lessons p on p.id = a.lesson_id
                        where p.id = :id and p.publish_date <= :today order by a.id""")
                        .param("id", id).param("today", today.get()).query().listOfRows()),
                "decks", Db.camel(jdbc.sql("""
                        select d.id, d.title from flashcard_decks d join public_lessons p on p.id = d.lesson_id
                        where p.id = :id and p.publish_date <= :today order by d.id""")
                        .param("id", id).param("today", today.get()).query().listOfRows()));
    }

    // ---- admin ----

    @GetMapping("/admin/assessments")
    public List<Map<String, Object>> adminList() {
        return Db.camel(jdbc.sql("select id, kind, title, area, status, lesson_id from assessments order by id desc limit 500")
                .query().listOfRows());
    }

    @GetMapping("/admin/assessments/{id}")
    public Map<String, Object> get(@PathVariable long id) {
        var a = Db.first(jdbc.sql("select * from assessments where id = :id").param("id", id).query().listOfRows(), "Test");
        List<Map<String, Object>> sections = new ArrayList<>();
        for (var s : jdbc.sql("select id, title from assessment_sections where assessment_id = :id order by position")
                .param("id", id).query().listOfRows()) {
            sections.add(Map.of("title", s.get("title"), "questionIds", jdbc.sql(
                    "select question_id from assessment_questions where section_id = :s order by position")
                    .param("s", s.get("id")).query(Long.class).list()));
        }
        a.put("sections", sections);
        return a;
    }

    @PostMapping("/admin/assessments") @ResponseStatus(HttpStatus.CREATED) @Transactional
    public Map<String, Object> create(@Valid @RequestBody Input in) {
        return Map.of("id", save(null, in));
    }

    @PutMapping("/admin/assessments/{id}") @Transactional
    public Map<String, Object> update(@PathVariable long id, @Valid @RequestBody Input in) {
        return Map.of("id", save(id, in));
    }

    @DeleteMapping("/admin/assessments/{id}") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable long id) {
        jdbc.sql("delete from assessments where id = :id").param("id", id).update();
    }

    private long save(Long id, Input in) {
        if (in.kind().equals("MOCK") && in.durationMinutes() == null)
            throw ApiException.badRequest("A mock test needs a duration");
        String sql = id == null ? """
                insert into assessments (kind, title, description, area, difficulty, status, duration_minutes,
                  marks_per_question, negative_marks, pass_percent, randomize, starts_at, ends_at)
                values (:kind, :title, :description, :area, :difficulty, :status, :duration, :marks, :negative,
                  :pass, :randomize, :starts, :ends) returning id""" : """
                update assessments set kind = :kind, title = :title, description = :description, area = :area,
                  difficulty = :difficulty, status = :status, duration_minutes = :duration,
                  marks_per_question = :marks, negative_marks = :negative, pass_percent = :pass,
                  randomize = :randomize, starts_at = :starts, ends_at = :ends where id = :id returning id""";
        var statement = jdbc.sql(sql)
                .param("kind", in.kind()).param("title", in.title().trim()).param("description", in.description())
                .param("area", in.area()).param("difficulty", in.difficulty()).param("status", in.status())
                .param("duration", in.durationMinutes()).param("marks", in.marksPerQuestion())
                .param("negative", in.negativeMarks()).param("pass", in.passPercent())
                .param("randomize", in.randomize())
                .param("starts", in.startsAt() == null ? null : Timestamp.from(in.startsAt()))
                .param("ends", in.endsAt() == null ? null : Timestamp.from(in.endsAt()));
        if (id != null) statement = statement.param("id", id);
        long saved = statement.query(Long.class).optional().orElseThrow(() -> ApiException.notFound("Test"));
        jdbc.sql("delete from assessment_sections where assessment_id = :id").param("id", saved).update();
        int position = 0;
        for (Section section : in.sections()) addSection(saved, section.title(), position++, section.questionIds());
        return saved;
    }

    private void addSection(long assessment, String title, int position, List<Long> ids) {
        long section = jdbc.sql("""
                insert into assessment_sections (assessment_id, title, position) values (:a, :title, :pos) returning id""")
                .param("a", assessment).param("title", title).param("pos", position).query(Long.class).single();
        int i = 0;
        for (Long q : new LinkedHashSet<>(ids)) {
            int added = jdbc.sql("""
                    insert into assessment_questions (section_id, question_id, position)
                    select :s, id, :pos from questions where id = :q and kind <> 'OPEN'""")
                    .param("s", section).param("q", q).param("pos", i++).update();
            if (added == 0) throw ApiException.badRequest("Question " + q + " does not exist or cannot be auto-graded");
        }
    }

    /** Daily publishing step: questions pasted on a lesson become that lesson's quiz. */
    @PostMapping("/admin/lessons/{lessonId}/quiz") @Transactional
    public Map<String, Object> lessonQuiz(@PathVariable long lessonId, @RequestBody QuestionController.Import body) {
        String title = jdbc.sql("select title from lessons where id = :id").param("id", lessonId)
                .query(String.class).optional().orElseThrow(() -> ApiException.notFound("Lesson"));
        List<Long> ids = questions.importFrom(body.format(), body.content());
        long quiz = jdbc.sql("select min(id) as id from assessments where lesson_id = :l").param("l", lessonId)
                .query().singleRow().get("id") instanceof Number n ? n.longValue() : jdbc.sql("""
                insert into assessments (kind, title, lesson_id, status) values ('QUIZ', :title, :l, 'PUBLISHED')
                returning id""")
                .param("title", title.length() > 150 ? title.substring(0, 150) + " - quiz" : title + " - quiz")
                .param("l", lessonId).query(Long.class).single();
        int position = jdbc.sql("select count(*) from assessment_sections where assessment_id = :a")
                .param("a", quiz).query(Integer.class).single();
        addSection(quiz, "Questions " + (position + 1), position, ids);
        return Map.of("imported", ids.size(), "assessmentId", quiz);
    }
}
