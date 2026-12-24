package com.genaiacademy.quiz;

import com.genaiacademy.common.ApiException;
import com.genaiacademy.common.Db;
import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1")
public class QuestionController {
    private final JdbcClient jdbc;
    private final QuestionService service;

    QuestionController(JdbcClient jdbc, QuestionService service) {
        this.jdbc = jdbc;
        this.service = service;
    }

    public record Answer(List<Long> selected) {}

    @GetMapping("/questions")
    List<Map<String, Object>> practice(@RequestParam(defaultValue = "") String topic,
            @RequestParam(defaultValue = "") String difficulty, @RequestParam(defaultValue = "") String category,
            @RequestParam(defaultValue = "") String classification, @RequestParam(defaultValue = "0") int page) {
        return Db.camel(jdbc.sql("""
                select id, kind, category, topic, difficulty, prompt, classification, source_url, source_year
                from questions where practice
                  and (:topic = '' or lower(topic) = lower(:topic)) and (:difficulty = '' or difficulty = :difficulty)
                  and (:category = '' or category = :category)
                  and (:classification = '' or classification = :classification)
                order by id limit 20 offset :offset""")
                .param("topic", topic).param("difficulty", difficulty).param("category", category)
                .param("classification", classification).param("offset", Math.max(page, 0) * 20)
                .query().listOfRows());
    }

    @GetMapping("/questions/{id}")
    Map<String, Object> one(@PathVariable long id) {
        var q = requirePractice(id);
        q.remove("explanation");
        q.put("options", Db.camel(jdbc.sql(
                "select id, body from answer_options where question_id = :id order by random()")
                .param("id", id).query().listOfRows()));
        return q;
    }

    @PostMapping("/questions/{id}/check")
    Map<String, Object> check(@PathVariable long id, @RequestBody Answer answer) {
        var q = requirePractice(id);
        List<Long> correct = jdbc.sql("select id from answer_options where question_id = :id and correct")
                .param("id", id).query(Long.class).list();
        boolean right = !correct.isEmpty() && answer.selected() != null
                && new HashSet<>(correct).equals(new HashSet<>(answer.selected()));
        return Map.of("correct", right, "correctIds", correct, "explanation", q.get("explanation"),
                "open", "OPEN".equals(q.get("kind")));
    }

    private Map<String, Object> requirePractice(long id) {
        return Db.first(jdbc.sql("""
                select id, kind, category, topic, difficulty, prompt, hint, explanation, classification,
                  source_url, source_year from questions where id = :id and practice""")
                .param("id", id).query().listOfRows(), "Question");
    }

    // ---- admin ----

    @GetMapping("/admin/questions")
    List<Map<String, Object>> list(@RequestParam(defaultValue = "") String q, @RequestParam(defaultValue = "0") int page) {
        return Db.camel(jdbc.sql("""
                select id, kind, topic, difficulty, prompt, classification, practice from questions
                where lower(prompt) like lower(concat('%', cast(:q as text), '%')) or lower(topic) = lower(:q)
                order by id desc limit 100 offset :offset""")
                .param("q", q).param("offset", Math.max(page, 0) * 100).query().listOfRows());
    }

    @GetMapping("/admin/questions/{id}")
    Map<String, Object> get(@PathVariable long id) {
        return service.get(id);
    }

    @PostMapping("/admin/questions") @ResponseStatus(HttpStatus.CREATED)
    Map<String, Object> create(@RequestBody QuestionInput in) {
        return Map.of("id", service.save(null, in));
    }

    @PutMapping("/admin/questions/{id}")
    Map<String, Object> update(@PathVariable long id, @RequestBody QuestionInput in) {
        return Map.of("id", service.save(id, in));
    }

    @DeleteMapping("/admin/questions/{id}") @ResponseStatus(HttpStatus.NO_CONTENT)
    void delete(@PathVariable long id) {
        if (jdbc.sql("delete from questions where id = :id").param("id", id).update() == 0)
            throw ApiException.notFound("Question");
    }

    public record Import(String format, String content) {}

    @PostMapping("/admin/questions/import")
    Map<String, Object> importQuestions(@RequestBody Import body) {
        return Map.of("imported", service.importFrom(body.format(), body.content()).size());
    }
}
