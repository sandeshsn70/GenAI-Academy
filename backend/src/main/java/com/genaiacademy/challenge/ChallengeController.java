package com.genaiacademy.challenge;

import com.fasterxml.jackson.databind.JsonNode;
import com.genaiacademy.common.*;
import com.genaiacademy.domain.OutputCompare;
import com.genaiacademy.progress.ProgressService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1")
public class ChallengeController {
    private final JdbcClient jdbc;
    private final Users users;
    private final Today today;
    private final ProgressService progress;
    private final ExecutionClient executor;
    private final TransactionTemplate tx;
    private final ConcurrentHashMap<Long, Long> lastRun = new ConcurrentHashMap<>();

    ChallengeController(JdbcClient jdbc, Users users, Today today, ProgressService progress,
                        ExecutionClient executor, TransactionTemplate tx) {
        this.jdbc = jdbc;
        this.users = users;
        this.today = today;
        this.progress = progress;
        this.executor = executor;
        this.tx = tx;
    }

    public record Test(@NotNull @Size(max = 100_000) String input, @NotNull @Size(max = 60_000) String expected,
                       boolean sample) {}

    public record Input(Long levelId, @NotBlank @Size(max = 160) String title, @NotBlank @Size(max = 20_000) String statement,
                        @NotNull @Size(max = 2000) String inputFormat, @NotNull @Size(max = 2000) String outputFormat,
                        @NotNull @Size(max = 2000) String constraints, @NotNull @Size(max = 4000) String explanation,
                        @NotNull @Size(max = 2000) String hints, @NotNull @Size(max = 20_000) String solution,
                        @NotNull @Pattern(regexp = "BEGINNER|EASY|MEDIUM|HARD|ADVANCED") String difficulty,
                        @NotBlank @Size(max = 60) String topic,
                        @NotNull @Pattern(regexp = "VERIFIED_PYQ|CANDIDATE_REPORTED|PYQ_INSPIRED|ORIGINAL") String classification,
                        @Size(max = 500) String sourceUrl, @Min(1990) @Max(2100) Integer sourceYear,
                        @Min(100) @Max(10_000) int timeLimitMs,
                        @NotNull @Pattern(regexp = "DRAFT|PUBLISHED") String status,
                        @NotEmpty @Size(max = 20) List<@Valid Test> tests) {}

    public record Submission(@NotNull @Pattern(regexp = "java|python") String language,
                             @NotBlank @Size(max = 20_000) String code, boolean samplesOnly) {}

    @GetMapping("/challenges")
    List<Map<String, Object>> list(@RequestParam(defaultValue = "") String difficulty,
                                   @RequestParam(defaultValue = "0") int page) {
        return Db.camel(jdbc.sql("""
                select id, title, difficulty, topic, classification from challenges
                where status = 'PUBLISHED' and (:difficulty = '' or difficulty = :difficulty)
                order by id limit 30 offset :offset""")
                .param("difficulty", difficulty).param("offset", Math.max(page, 0) * 30).query().listOfRows());
    }

    /** The same challenge for everyone on a given day. */
    @GetMapping("/challenges/daily")
    Map<String, Object> daily() {
        long count = jdbc.sql("select count(*) from challenges where status = 'PUBLISHED'").query(Long.class).single();
        if (count == 0) return Map.of();
        return Db.first(jdbc.sql("""
                select id, title, difficulty, topic from challenges where status = 'PUBLISHED'
                order by id limit 1 offset :offset""")
                .param("offset", Math.floorMod(today.get().toEpochDay(), count)).query().listOfRows(), "Challenge");
    }

    @GetMapping("/challenges/{id}")
    Map<String, Object> one(@PathVariable long id, Authentication auth) {
        boolean admin = Users.isAdmin(auth);
        var c = Db.first(jdbc.sql("""
                select id, level_id, title, statement, input_format, output_format, constraints, explanation, hints,
                  solution, difficulty, topic, classification, source_url, source_year
                from challenges where id = :id and (status = 'PUBLISHED' or :admin)""")
                .param("id", id).param("admin", admin).query().listOfRows(), "Challenge");
        Long u = users.id(auth);
        boolean solved = u != null && jdbc.sql("""
                select exists(select 1 from submissions where user_id = :u and challenge_id = :c and verdict = 'ACCEPTED')""")
                .param("u", u).param("c", id).query(Boolean.class).single();
        if (!solved && !admin) {
            c.remove("solution");
            c.remove("explanation");
        }
        c.put("solved", solved);
        c.put("samples", Db.camel(jdbc.sql(
                "select input, expected from test_cases where challenge_id = :c and sample order by position")
                .param("c", id).query().listOfRows()));
        return c;
    }

    @PostMapping("/challenges/{id}/submissions")
    Map<String, Object> submit(@PathVariable long id, @Valid @RequestBody Submission body, Authentication auth) {
        long u = users.id(auth);
        long now = System.currentTimeMillis();
        Long previous = lastRun.put(u, now);
        if (previous != null && now - previous < 3000)
            throw new ApiException(HttpStatus.TOO_MANY_REQUESTS, "Wait a few seconds between runs");

        var c = Db.first(jdbc.sql("""
                select time_limit_ms from challenges where id = :id and (status = 'PUBLISHED' or :admin)""")
                .param("id", id).param("admin", Users.isAdmin(auth)).query().listOfRows(), "Challenge");
        var tests = jdbc.sql("""
                select input, expected, sample from test_cases where challenge_id = :c
                  and (sample or not :samplesOnly) order by position""")
                .param("c", id).param("samplesOnly", body.samplesOnly()).query().listOfRows();
        if (tests.isEmpty()) throw ApiException.badRequest("This challenge has no test cases to run");

        // No transaction is open while the code runs.
        JsonNode run = executor.run(body.language(), body.code(),
                tests.stream().map(t -> (String) t.get("input")).toList(), (int) Db.num(c.get("timeLimitMs")));

        String verdict = "ACCEPTED";
        int passed = 0;
        List<Map<String, Object>> details = new ArrayList<>();
        String compileError = run.path("compileError").asText(null);
        if (compileError != null) verdict = "COMPILE_ERROR";
        else {
            JsonNode results = run.path("results");
            for (int i = 0; i < tests.size() && verdict.equals("ACCEPTED"); i++) {
                JsonNode r = results.path(i);
                String status = r.path("status").asText("RUNTIME_ERROR");
                boolean ok = status.equals("OK")
                        && OutputCompare.matches((String) tests.get(i).get("expected"), r.path("stdout").asText());
                if (ok) passed++;
                else verdict = status.equals("OK") ? "WRONG_ANSWER" : status;
                // Output is shown for sample tests only, so hidden inputs cannot be printed back.
                if (Boolean.TRUE.equals(tests.get(i).get("sample")))
                    details.add(Map.of("passed", ok, "stdout", r.path("stdout").asText(), "stderr", r.path("stderr").asText()));
            }
        }

        if (!body.samplesOnly()) {
            String finalVerdict = verdict;
            int finalPassed = passed;
            tx.executeWithoutResult(status -> {
                jdbc.sql("""
                        insert into submissions (user_id, challenge_id, language, source, verdict, passed, total)
                        values (:u, :c, :language, :source, :verdict, :passed, :total)""")
                        .param("u", u).param("c", id).param("language", body.language()).param("source", body.code())
                        .param("verdict", finalVerdict).param("passed", finalPassed).param("total", tests.size()).update();
                progress.touch(u);
                if (finalVerdict.equals("ACCEPTED")) {
                    progress.award(u, "CHALLENGE", id, 30);
                    progress.evaluate(u);
                }
            });
        }
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("verdict", verdict);
        out.put("passed", passed);
        out.put("total", tests.size());
        out.put("compileError", compileError);
        out.put("samples", details);
        return out;
    }

    // ---- admin ----

    @GetMapping("/admin/challenges")
    List<Map<String, Object>> adminList() {
        return Db.camel(jdbc.sql("select id, title, difficulty, status, level_id from challenges order by id desc limit 500")
                .query().listOfRows());
    }

    @GetMapping("/admin/challenges/{id}")
    Map<String, Object> get(@PathVariable long id) {
        var c = Db.first(jdbc.sql("select * from challenges where id = :id").param("id", id).query().listOfRows(), "Challenge");
        c.put("tests", Db.camel(jdbc.sql(
                "select input, expected, sample from test_cases where challenge_id = :id order by position")
                .param("id", id).query().listOfRows()));
        return c;
    }

    @PostMapping("/admin/challenges") @ResponseStatus(HttpStatus.CREATED)
    Map<String, Object> create(@Valid @RequestBody Input in) {
        return Map.of("id", tx.execute(status -> save(null, in)));
    }

    @PutMapping("/admin/challenges/{id}")
    Map<String, Object> update(@PathVariable long id, @Valid @RequestBody Input in) {
        return Map.of("id", tx.execute(status -> save(id, in)));
    }

    @DeleteMapping("/admin/challenges/{id}") @ResponseStatus(HttpStatus.NO_CONTENT)
    void delete(@PathVariable long id) {
        jdbc.sql("delete from challenges where id = :id").param("id", id).update();
    }

    private long save(Long id, Input in) {
        String sql = id == null ? """
                insert into challenges (level_id, title, statement, input_format, output_format, constraints,
                  explanation, hints, solution, difficulty, topic, classification, source_url, source_year,
                  time_limit_ms, status)
                values (:level, :title, :statement, :inputFormat, :outputFormat, :constraints, :explanation, :hints,
                  :solution, :difficulty, :topic, :classification, :url, :year, :limit, :status) returning id""" : """
                update challenges set level_id = :level, title = :title, statement = :statement,
                  input_format = :inputFormat, output_format = :outputFormat, constraints = :constraints,
                  explanation = :explanation, hints = :hints, solution = :solution, difficulty = :difficulty,
                  topic = :topic, classification = :classification, source_url = :url, source_year = :year,
                  time_limit_ms = :limit, status = :status where id = :id returning id""";
        var statement = jdbc.sql(sql).param("level", in.levelId()).param("title", in.title())
                .param("statement", in.statement()).param("inputFormat", in.inputFormat())
                .param("outputFormat", in.outputFormat()).param("constraints", in.constraints())
                .param("explanation", in.explanation()).param("hints", in.hints()).param("solution", in.solution())
                .param("difficulty", in.difficulty()).param("topic", in.topic())
                .param("classification", in.classification())
                .param("url", in.sourceUrl() == null || in.sourceUrl().isBlank() ? null : in.sourceUrl())
                .param("year", in.sourceYear()).param("limit", in.timeLimitMs()).param("status", in.status());
        if (id != null) statement = statement.param("id", id);
        long saved = statement.query(Long.class).optional().orElseThrow(() -> ApiException.notFound("Challenge"));
        jdbc.sql("delete from test_cases where challenge_id = :id").param("id", saved).update();
        int position = 0;
        for (Test t : in.tests()) {
            jdbc.sql("""
                    insert into test_cases (challenge_id, input, expected, sample, position)
                    values (:c, :input, :expected, :sample, :pos)""")
                    .param("c", saved).param("input", t.input()).param("expected", t.expected())
                    .param("sample", t.sample()).param("pos", position++).update();
        }
        return saved;
    }
}
