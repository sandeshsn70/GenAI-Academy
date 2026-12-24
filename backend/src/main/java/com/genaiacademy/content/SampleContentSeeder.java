package com.genaiacademy.content;

import com.genaiacademy.config.AppProperties;
import java.io.IOException;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Adds GenAI Day 01 once, only while the course is still empty. */
@Component
public class SampleContentSeeder implements ApplicationRunner {
    private final CourseRepository courses;
    private final ModuleRepository modules;
    private final ContentService service;
    private final AppProperties props;

    SampleContentSeeder(CourseRepository courses, ModuleRepository modules, ContentService service, AppProperties props) {
        this.courses = courses;
        this.modules = modules;
        this.service = service;
        this.props = props;
    }

    @Override @Transactional
    public void run(ApplicationArguments args) throws IOException {
        if (!props.seedSample()) return;
        var course = courses.findBySlug("generative-ai-30-days").orElse(null);
        if (course == null || !modules.findByCourseIdOrderByPositionAscIdAsc(course.getId()).isEmpty()) return;
        Long module = service.createModule(course.getId(), new Dtos.ModuleRequest("Week 1 - Foundations", 1));
        Long lesson = service.createLesson(module, new Dtos.LessonRequest(
                "Day 01 - What is Generative AI?", "Sample lesson. Replace it from the admin dashboard.",
                1, Difficulty.BEGINNER, 20, null,
                "## Generative AI\nGenerative AI models **create new content** such as text, images or code.\n\n"
                        + "- A language model predicts the next token.\n- It repeats that step to build an answer.\n"
                        + "- A fluent answer can still be wrong, so verify facts.",
                "tokens = [\"Generative\", \" AI\", \" creates\"]\nprint(\"\".join(tokens))", "", null));
        byte[] html = new ClassPathResource("sample-content/day01-placeholder.html").getInputStream().readAllBytes();
        service.uploadVisualizer(lesson, "day01-placeholder.html", html);
        service.setStatus(lesson, Status.PUBLISHED);
    }
}
