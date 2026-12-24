package com.genaiacademy.progress;

import com.genaiacademy.common.Db;
import com.genaiacademy.common.Today;
import com.genaiacademy.domain.Progression;
import java.sql.Date;
import java.util.Map;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** XP, streaks, levels and achievements. All derived on the server. */
@Service
@Transactional
public class ProgressService {
    private final JdbcClient jdbc;
    private final Today today;

    ProgressService(JdbcClient jdbc, Today today) {
        this.jdbc = jdbc;
        this.today = today;
    }

    public void touch(long user) {
        jdbc.sql("insert into activity_days (user_id, day) values (:u, :day) on conflict do nothing")
                .param("u", user).param("day", today.get()).update();
    }

    /** Each thing earns XP once, however often it is repeated. */
    public void award(long user, String kind, long ref, int xp) {
        jdbc.sql("insert into activity (user_id, kind, ref_id, xp) values (:u, :kind, :ref, :xp) on conflict do nothing")
                .param("u", user).param("kind", kind).param("ref", ref).param("xp", xp).update();
    }

    public int streak(long user) {
        var days = jdbc.sql("select day from activity_days where user_id = :u order by day desc limit 400")
                .param("u", user).query(Date.class).list().stream().map(Date::toLocalDate).toList();
        return Progression.streak(days, today.get());
    }

    public long xp(long user) {
        return jdbc.sql("select coalesce(sum(xp), 0) from activity where user_id = :u")
                .param("u", user).query(Long.class).single();
    }

    public void evaluate(long user) {
        var levels = jdbc.sql("""
                select l.id, l.pass_percent, l.xp_reward, l.assessment_id,
                  (select max(percent) from attempts a where a.user_id = :u and a.assessment_id = l.assessment_id
                     and a.submitted_at is not null) as best,
                  (select count(*) from challenges c where c.level_id = l.id and c.status = 'PUBLISHED') as total,
                  (select count(*) from challenges c where c.level_id = l.id and c.status = 'PUBLISHED'
                     and exists (select 1 from submissions s where s.challenge_id = c.id and s.user_id = :u
                       and s.verdict = 'ACCEPTED')) as solved
                from levels l where l.status = 'PUBLISHED'""")
                .param("u", user).query().listOfRows();
        for (Map<String, Object> l : levels) {
            boolean hasQuiz = l.get("assessment_id") != null;
            long total = Db.num(l.get("total"));
            if (!hasQuiz && total == 0) continue;
            int pass = (int) Db.num(l.get("pass_percent"));
            if (hasQuiz && (l.get("best") == null || Db.num(l.get("best")) < pass)) continue;
            if (Db.num(l.get("solved")) < total) continue;
            int stars = hasQuiz ? Math.max(1, Progression.stars((int) Db.num(l.get("best")), pass)) : 3;
            complete(user, Db.num(l.get("id")), stars, (int) Db.num(l.get("xp_reward")));
        }
        achievements(user);
    }

    public void complete(long user, long level, int stars, int xp) {
        jdbc.sql("""
                insert into level_progress (user_id, level_id, stars) values (:u, :l, :stars)
                on conflict (user_id, level_id) do update set stars = greatest(level_progress.stars, excluded.stars)""")
                .param("u", user).param("l", level).param("stars", stars).update();
        award(user, "LEVEL", level, xp);
    }

    public void achievements(long user) {
        unlock(user, "XP", xp(user));
        unlock(user, "STREAK", streak(user));
        for (var row : jdbc.sql("""
                select case when kind = 'MOCK' then 'QUIZ' else kind end as metric, count(*) as n
                from activity where user_id = :u group by 1""")
                .param("u", user).query().listOfRows()) {
            unlock(user, (String) row.get("metric"), Db.num(row.get("n")));
        }
    }

    private void unlock(long user, String metric, long value) {
        jdbc.sql("""
                insert into user_achievements (user_id, code)
                select :u, code from achievements where metric = :metric and threshold <= :value
                on conflict do nothing""")
                .param("u", user).param("metric", metric).param("value", value).update();
    }
}
