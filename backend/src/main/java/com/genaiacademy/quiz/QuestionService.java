package com.genaiacademy.quiz;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.genaiacademy.common.ApiException;
import com.genaiacademy.common.Db;
import com.genaiacademy.domain.Csv;
import java.util.*;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class QuestionService {
    private static final Set<String> KINDS = Set.of("SINGLE", "MULTI", "OPEN");
    private static final Set<String> CATEGORIES = Set.of("MCQ", "SCENARIO", "OUTPUT", "PSEUDOCODE", "DEBUGGING",
            "PROMPT", "SYSTEM_DESIGN", "SQL", "ALGORITHM");
    private static final Set<String> LEVELS = Set.of("BEGINNER", "EASY", "MEDIUM", "HARD", "ADVANCED");
    private static final Set<String> CLASSES = Set.of("VERIFIED_PYQ", "CANDIDATE_REPORTED", "PYQ_INSPIRED", "ORIGINAL");

    private final JdbcClient jdbc;
    private final ObjectMapper json;

    QuestionService(JdbcClient jdbc, ObjectMapper json) {
        this.jdbc = jdbc;
        this.json = json;
    }

    private static String or(String value, String fallback) {
        return value == null || value.isBlank() ? fallback : value.trim();
    }

    private static String oneOf(String value, String fallback, Set<String> allowed, String field) {
        String v = or(value, fallback).toUpperCase(Locale.ROOT);
        if (!allowed.contains(v)) throw ApiException.badRequest(field + " must be one of " + allowed);
        return v;
    }

    private static String limit(String value, int max, String field) {
        String v = value == null ? "" : value.trim();
        if (v.length() > max) throw ApiException.badRequest(field + " is longer than " + max + " characters");
        return v;
    }

    @Transactional
    public long save(Long id, QuestionInput in) {
        String kind = oneOf(in.kind(), "SINGLE", KINDS, "kind");
        String classification = oneOf(in.classification(), "ORIGINAL", CLASSES, "classification");
        String prompt = limit(in.prompt(), 4000, "prompt");
        if (prompt.isEmpty()) throw ApiException.badRequest("prompt is required");
        String url = limit(in.sourceUrl(), 500, "sourceUrl");
        boolean claimsSource = classification.equals("VERIFIED_PYQ") || classification.equals("CANDIDATE_REPORTED");
        if ((claimsSource || !url.isEmpty()) && !url.matches("https?://\\S+"))
            throw ApiException.badRequest("A sourced question needs an http(s) source URL");
        if (in.sourceYear() != null && (in.sourceYear() < 1990 || in.sourceYear() > 2100))
            throw ApiException.badRequest("sourceYear is out of range");

        List<QuestionInput.Option> options = in.options() == null ? List.of() : in.options();
        long right = options.stream().filter(QuestionInput.Option::correct).count();
        if (kind.equals("OPEN")) options = List.of();
        else if (options.size() < 2 || right < 1 || (kind.equals("SINGLE") && right != 1))
            throw ApiException.badRequest("Choice questions need two or more options and the right number of correct ones: " + prompt);

        String sql = id == null ? """
                insert into questions (kind, category, topic, difficulty, prompt, explanation, hint,
                  classification, source_url, source_year, practice)
                values (:kind, :category, :topic, :difficulty, :prompt, :explanation, :hint,
                  :classification, :url, :year, :practice) returning id""" : """
                update questions set kind = :kind, category = :category, topic = :topic, difficulty = :difficulty,
                  prompt = :prompt, explanation = :explanation, hint = :hint, classification = :classification,
                  source_url = :url, source_year = :year, practice = :practice where id = :id returning id""";
        var statement = jdbc.sql(sql)
                .param("kind", kind)
                .param("category", oneOf(in.category(), "MCQ", CATEGORIES, "category"))
                .param("topic", limit(or(in.topic(), "General"), 60, "topic"))
                .param("difficulty", oneOf(in.difficulty(), "BEGINNER", LEVELS, "difficulty"))
                .param("prompt", prompt)
                .param("explanation", limit(in.explanation(), 4000, "explanation"))
                .param("hint", limit(in.hint(), 1000, "hint"))
                .param("classification", classification)
                .param("url", url.isEmpty() ? null : url)
                .param("year", in.sourceYear())
                .param("practice", Boolean.TRUE.equals(in.practice()));
        if (id != null) statement = statement.param("id", id);
        long saved = statement.query(Long.class).optional().orElseThrow(() -> ApiException.notFound("Question"));

        // Update options in place by position, so ids used by earlier attempts stay valid.
        List<Long> old = jdbc.sql("select id from answer_options where question_id = :q order by position")
                .param("q", saved).query(Long.class).list();
        for (int i = 0; i < Math.max(old.size(), options.size()); i++) {
            if (i >= options.size()) {
                jdbc.sql("delete from answer_options where id = :id").param("id", old.get(i)).update();
                continue;
            }
            String body = limit(options.get(i).body(), 1000, "option");
            if (body.isEmpty()) throw ApiException.badRequest("Options cannot be empty");
            if (i < old.size())
                jdbc.sql("update answer_options set body = :body, correct = :correct, position = :pos where id = :id")
                        .param("body", body).param("correct", options.get(i).correct()).param("pos", i)
                        .param("id", old.get(i)).update();
            else
                jdbc.sql("insert into answer_options (question_id, body, correct, position) values (:q, :body, :correct, :pos)")
                        .param("q", saved).param("body", body).param("correct", options.get(i).correct())
                        .param("pos", i).update();
        }
        return saved;
    }

    public Map<String, Object> get(long id) {
        var question = Db.first(jdbc.sql("select * from questions where id = :id").param("id", id)
                .query().listOfRows(), "Question");
        question.put("options", Db.camel(jdbc.sql(
                "select id, body, correct from answer_options where question_id = :id order by position")
                .param("id", id).query().listOfRows()));
        return question;
    }

    /** All or nothing: one bad row rejects the whole file. */
    @Transactional
    public List<Long> importFrom(String format, String content) {
        List<QuestionInput> items;
        try {
            if ("json".equalsIgnoreCase(format)) {
                items = json.readValue(content, new TypeReference<List<QuestionInput>>() {});
            } else {
                items = Csv.parse(content).stream().map(QuestionService::fromCsv).toList();
            }
        } catch (JsonProcessingException e) {
            throw ApiException.badRequest("Invalid JSON: " + e.getOriginalMessage());
        } catch (IllegalArgumentException e) {
            throw ApiException.badRequest(e.getMessage());
        }
        if (items.isEmpty() || items.size() > 500) throw ApiException.badRequest("Import 1 to 500 questions at a time");
        return items.stream().map(item -> save(null, item)).toList();
    }

    /** Columns: prompt, option1..option8, correct (e.g. 2 or 1;3), explanation, topic, difficulty, ... */
    private static QuestionInput fromCsv(Map<String, String> row) {
        Set<String> correct = new HashSet<>(Arrays.asList(row.getOrDefault("correct", "").split("[;| ]+")));
        List<QuestionInput.Option> options = new ArrayList<>();
        for (int i = 1; i <= 8; i++) {
            String body = row.getOrDefault("option" + i, "");
            if (!body.isBlank()) options.add(new QuestionInput.Option(body, correct.contains(String.valueOf(i))));
        }
        String year = row.getOrDefault("source_year", "");
        String kind = options.isEmpty() ? "OPEN" : options.stream().filter(QuestionInput.Option::correct).count() > 1 ? "MULTI" : "SINGLE";
        return new QuestionInput(or(row.get("kind"), kind), row.get("category"), row.get("topic"), row.get("difficulty"),
                row.get("prompt"), row.get("explanation"), row.get("hint"), row.get("classification"),
                row.get("source_url"), year.matches("\\d{4}") ? Integer.valueOf(year) : null,
                "true".equalsIgnoreCase(row.get("practice")), options);
    }
}
