package com.genaiacademy.admin;

import com.genaiacademy.common.Db;
import java.util.*;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/admin")
public class AnalyticsController {
    private final JdbcClient jdbc;

    AnalyticsController(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @GetMapping("/analytics")
    Map<String, Object> analytics() {
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("totals", Db.camel(jdbc.sql("""
                select (select count(*) from users) as students,
                  (select count(distinct user_id) from activity_days where day > current_date - 7) as active_this_week,
                  (select count(*) from lessons where status = 'PUBLISHED') as published_lessons,
                  (select count(*) from attempts where submitted_at is not null) as attempts,
                  (select count(*) from submissions) as submissions""").query().singleRow()));
        out.put("tests", Db.camel(jdbc.sql("""
                select s.title, count(*) as attempts, round(avg(t.percent)) as average_percent
                from attempts t join assessments s on s.id = t.assessment_id where t.submitted_at is not null
                group by s.id, s.title order by count(*) desc limit 20""").query().listOfRows()));
        return out;
    }

    @GetMapping("/students")
    List<Map<String, Object>> students(@RequestParam(defaultValue = "0") int page) {
        return Db.camel(jdbc.sql("""
                select u.id, u.display_name, u.created_at,
                  (select coalesce(sum(xp), 0) from activity a where a.user_id = u.id) as xp,
                  (select count(*) from lesson_progress p where p.user_id = u.id) as lessons,
                  (select count(*) from level_progress p where p.user_id = u.id) as levels,
                  (select max(day)::text from activity_days d where d.user_id = u.id) as last_active
                from users u order by u.id desc limit 50 offset :offset""")
                .param("offset", Math.max(page, 0) * 50).query().listOfRows());
    }
}
