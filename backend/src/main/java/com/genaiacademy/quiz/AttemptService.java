package com.genaiacademy.quiz;

import com.genaiacademy.common.ApiException;
import com.genaiacademy.common.Db;
import com.genaiacademy.common.Today;
import com.genaiacademy.domain.Scoring;
import com.genaiacademy.progress.ProgressService;
import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.*;
import java.util.stream.Collectors;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** The server owns the clock, the answers and the score. */
@Service
@Transactional
public class AttemptService {
    private static final long GRACE_SECONDS = 5;

    private final JdbcClient jdbc;
    private final Today today;
    private final ProgressService progress;

    AttemptService(JdbcClient jdbc, Today today, ProgressService progress) {
        this.jdbc = jdbc;
        this.today = today;
        this.progress = progress;
    }

    public UUID start(long assessmentId, Long userId, boolean admin) {
        var a = Db.first(jdbc.sql("""
                select a.duration_minutes, a.randomize, a.starts_at, a.ends_at,
                  ((a.lesson_id is null and a.status = 'PUBLISHED') or exists (select 1 from public_lessons p
                     where p.id = a.lesson_id and p.publish_date <= :today)) as live
                from assessments a where a.id = :id""")
                .param("id", assessmentId).param("today", today.get()).query().listOfRows(), "Test");
        Instant now = Instant.now();
        Instant starts = instant(a.get("startsAt")), ends = instant(a.get("endsAt"));
        if (!admin) {
            if (!Boolean.TRUE.equals(a.get("live"))) throw ApiException.notFound("Test");
            if (starts != null && now.isBefore(starts)) throw ApiException.badRequest("This test has not opened yet");
            if (ends != null && now.isAfter(ends)) throw ApiException.badRequest("This test has closed");
        }
        Instant deadline = a.get("durationMinutes") == null ? null : now.plusSeconds(60 * Db.num(a.get("durationMinutes")));
        if (!admin && deadline != null && ends != null && ends.isBefore(deadline)) deadline = ends;

        var rows = jdbc.sql("""
                select aq.question_id, s.title, s.position from assessment_questions aq
                join assessment_sections s on s.id = aq.section_id
                where s.assessment_id = :id order by s.position, aq.position""")
                .param("id", assessmentId).query().listOfRows();
        if (rows.isEmpty()) throw ApiException.badRequest("This test has no questions yet");
        if (Boolean.TRUE.equals(a.get("randomize"))) {
            rows = new ArrayList<>(rows);
            Collections.shuffle(rows);
            rows.sort(Comparator.comparingLong(r -> Db.num(r.get("position")))); // stable: sections stay together
        }

        UUID id = UUID.randomUUID();
        jdbc.sql("""
                insert into attempts (id, assessment_id, user_id, started_at, deadline)
                values (:id, :a, :u, :started, :deadline)""")
                .param("id", id).param("a", assessmentId).param("u", userId).param("started", Timestamp.from(now))
                .param("deadline", deadline == null ? null : Timestamp.from(deadline)).update();
        Set<Long> seen = new HashSet<>();
        int position = 0;
        for (var row : rows) {
            if (!seen.add(Db.num(row.get("question_id")))) continue;
            jdbc.sql("""
                    insert into attempt_questions (attempt_id, question_id, section_title, position)
                    values (:a, :q, :section, :pos)""")
                    .param("a", id).param("q", row.get("question_id")).param("section", row.get("title"))
                    .param("pos", position++).update();
        }
        return id;
    }

    public Map<String, Object> view(UUID id, Long userId) {
        var attempt = load(id, userId);
        if (attempt.get("submittedAt") == null && expired(attempt)) {
            finalizeAttempt(id);
            attempt = load(id, userId);
        }
        boolean done = attempt.get("submittedAt") != null;

        var options = jdbc.sql("""
                select o.id, o.question_id, o.body, o.correct from answer_options o
                join attempt_questions aq on aq.question_id = o.question_id
                where aq.attempt_id = :id order by o.question_id, o.position""")
                .param("id", id).query().listOfRows().stream()
                .collect(Collectors.groupingBy(o -> Db.num(o.get("question_id"))));

        List<Map<String, Object>> list = new ArrayList<>();
        Map<String, int[]> topics = new TreeMap<>();
        for (var q : Db.camel(jdbc.sql("""
                select q.id, q.kind, q.prompt, q.topic, q.explanation, q.classification, q.source_url, q.source_year,
                  aq.section_title, aq.selected, aq.marked, aq.locked, aq.correct
                from attempt_questions aq join questions q on q.id = aq.question_id
                where aq.attempt_id = :id order by aq.position""")
                .param("id", id).query().listOfRows())) {
            boolean reveal = done || Boolean.TRUE.equals(q.get("locked"));
            var own = new ArrayList<>(options.getOrDefault(Db.num(q.get("id")), List.of()));
            // Seeded, so the order survives a page reload.
            if (Boolean.TRUE.equals(attempt.get("randomize")))
                Collections.shuffle(own, new Random(id.getLeastSignificantBits() ^ Db.num(q.get("id"))));
            q.put("options", own.stream().map(o -> {
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("id", o.get("id"));
                m.put("body", o.get("body"));
                if (reveal) m.put("correct", o.get("correct"));
                return m;
            }).toList());
            q.put("selected", ids((String) q.get("selected")));
            if (done) {
                int[] t = topics.computeIfAbsent((String) q.get("topic"), k -> new int[2]);
                if (Boolean.TRUE.equals(q.get("correct"))) t[0]++;
                t[1]++;
            }
            if (!reveal) {
                q.remove("explanation");
                q.remove("correct");
            }
            list.add(q);
        }
        attempt.put("id", id);
        attempt.put("submitted", done);
        Instant deadline = instant(attempt.get("deadline"));
        attempt.put("remainingSeconds", deadline == null || done ? null
                : Math.max(0, deadline.getEpochSecond() - Instant.now().getEpochSecond()));
        attempt.put("questions", list);
        attempt.put("topics", topics.entrySet().stream().map(e ->
                Map.of("topic", e.getKey(), "correct", e.getValue()[0], "total", e.getValue()[1])).toList());
        attempt.remove("userId");
        return attempt;
    }

    public void answer(UUID id, long questionId, Long userId, List<Long> selected, boolean marked) {
        var attempt = load(id, userId);
        if (attempt.get("submittedAt") != null || expired(attempt))
            throw new ApiException(HttpStatus.CONFLICT, "This attempt is closed");
        var q = Db.first(jdbc.sql("""
                select q.kind, aq.locked from attempt_questions aq join questions q on q.id = aq.question_id
                where aq.attempt_id = :a and aq.question_id = :q""")
                .param("a", id).param("q", questionId).query().listOfRows(), "Question");
        if (Boolean.TRUE.equals(q.get("locked"))) throw new ApiException(HttpStatus.CONFLICT, "Already checked");
        Set<Long> chosen = new TreeSet<>(selected == null ? List.of() : selected);
        Set<Long> valid = new HashSet<>(jdbc.sql("select id from answer_options where question_id = :q")
                .param("q", questionId).query(Long.class).list());
        if (!valid.containsAll(chosen) || ("SINGLE".equals(q.get("kind")) && chosen.size() > 1))
            throw ApiException.badRequest("Invalid selection");
        jdbc.sql("update attempt_questions set selected = :s, marked = :m where attempt_id = :a and question_id = :q")
                .param("s", chosen.stream().map(String::valueOf).collect(Collectors.joining(",")))
                .param("m", marked).param("a", id).param("q", questionId).update();
    }

    /** Instant feedback for quizzes. The answer is locked once revealed. */
    public void check(UUID id, long questionId, Long userId, List<Long> selected) {
        if (!"QUIZ".equals(load(id, userId).get("kind")))
            throw ApiException.badRequest("Mock tests show answers only after you submit");
        answer(id, questionId, userId, selected, false);
        Set<Long> right = correctOptions(questionId);
        jdbc.sql("update attempt_questions set locked = true, correct = :c where attempt_id = :a and question_id = :q")
                .param("c", right.equals(new HashSet<>(selected == null ? List.of() : selected)))
                .param("a", id).param("q", questionId).update();
    }

    public void submit(UUID id, Long userId) {
        load(id, userId);
        finalizeAttempt(id);
    }

    /** Safe to call twice: only the call that sets submitted_at grades the attempt. */
    public void finalizeAttempt(UUID id) {
        int claimed = jdbc.sql("update attempts set submitted_at = :now where id = :id and submitted_at is null")
                .param("now", Timestamp.from(Instant.now())).param("id", id).update();
        if (claimed == 0) return;
        var a = Db.first(jdbc.sql("""
                select s.marks_per_question, s.negative_marks, s.pass_percent from attempts t
                join assessments s on s.id = t.assessment_id where t.id = :id""")
                .param("id", id).query().listOfRows(), "Attempt");
        double marks = ((BigDecimal) a.get("marksPerQuestion")).doubleValue();
        double negative = ((BigDecimal) a.get("negativeMarks")).doubleValue();
        double score = 0, max = 0;
        for (var row : jdbc.sql("select question_id, selected from attempt_questions where attempt_id = :id")
                .param("id", id).query().listOfRows()) {
            var mark = Scoring.grade(correctOptions(Db.num(row.get("question_id"))),
                    new HashSet<>(ids((String) row.get("selected"))), marks, negative);
            score += mark.awarded();
            max += marks;
            jdbc.sql("update attempt_questions set correct = :c where attempt_id = :a and question_id = :q")
                    .param("c", mark.correct()).param("a", id).param("q", row.get("question_id")).update();
        }
        int percent = Scoring.percent(score, max);
        jdbc.sql("update attempts set score = :s, max_score = :m, percent = :p, passed = :passed where id = :id")
                .param("s", BigDecimal.valueOf(score)).param("m", BigDecimal.valueOf(max)).param("p", percent)
                .param("passed", percent >= Db.num(a.get("passPercent"))).param("id", id).update();
        reward(id);
    }

    /** Attaches guest attempts to an account after sign-in. The attempt id is the guest's proof. */
    public void claim(UUID id, long userId) {
        int moved = jdbc.sql("update attempts set user_id = :u where id = :id and user_id is null")
                .param("u", userId).param("id", id).update();
        if (moved == 1) reward(id);
    }

    private void reward(UUID id) {
        var t = Db.first(jdbc.sql("""
                select t.user_id, t.assessment_id, t.passed, s.kind from attempts t
                join assessments s on s.id = t.assessment_id where t.id = :id and t.submitted_at is not null""")
                .param("id", id).query().listOfRows(), "Attempt");
        if (t.get("userId") == null) return;
        long user = Db.num(t.get("userId"));
        progress.touch(user);
        if (Boolean.TRUE.equals(t.get("passed")))
            progress.award(user, (String) t.get("kind"), Db.num(t.get("assessmentId")),
                    "MOCK".equals(t.get("kind")) ? 50 : 20);
        progress.evaluate(user);
    }

    private Map<String, Object> load(UUID id, Long userId) {
        var row = Db.first(jdbc.sql("""
                select t.user_id, t.assessment_id, t.started_at, t.deadline, t.submitted_at, t.score, t.max_score,
                  t.percent, t.passed, s.title, s.kind, s.randomize, s.marks_per_question, s.negative_marks,
                  s.pass_percent from attempts t join assessments s on s.id = t.assessment_id where t.id = :id""")
                .param("id", id).query().listOfRows(), "Attempt");
        if (row.get("userId") != null && (userId == null || Db.num(row.get("userId")) != userId))
            throw ApiException.notFound("Attempt");
        return row;
    }

    private boolean expired(Map<String, Object> attempt) {
        Instant deadline = instant(attempt.get("deadline"));
        return deadline != null && Instant.now().isAfter(deadline.plusSeconds(GRACE_SECONDS));
    }

    private Set<Long> correctOptions(long questionId) {
        return new HashSet<>(jdbc.sql("select id from answer_options where question_id = :q and correct")
                .param("q", questionId).query(Long.class).list());
    }

    private static List<Long> ids(String csv) {
        return csv.isEmpty() ? List.of() : Arrays.stream(csv.split(",")).map(Long::valueOf).toList();
    }

    private static Instant instant(Object value) {
        return value == null ? null : ((Timestamp) value).toInstant();
    }
}
