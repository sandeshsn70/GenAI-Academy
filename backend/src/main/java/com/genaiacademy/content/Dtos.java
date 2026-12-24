package com.genaiacademy.content;

import jakarta.validation.constraints.*;
import java.time.LocalDate;
import java.util.List;

public final class Dtos {
    private Dtos() {}

    public record CourseRequest(
            @NotBlank @Size(max = 120) @Pattern(regexp = "[a-z0-9]+(-[a-z0-9]+)*", message = "use lowercase letters, digits and hyphens") String slug,
            @NotBlank @Size(max = 160) String title,
            @NotNull @Size(max = 2000) String description,
            @NotNull Status status,
            @Min(0) int position) {}

    public record ModuleRequest(@NotBlank @Size(max = 160) String title, @Min(0) int position) {}

    public record LessonRequest(
            @NotBlank @Size(max = 160) String title,
            @NotNull @Size(max = 2000) String description,
            @Min(0) int lessonNumber,
            @NotNull Difficulty difficulty,
            @Min(1) @Max(1000) int durationMinutes,
            @Size(max = 300) String youtubeUrl,
            @NotNull @Size(max = 100_000) String theory,
            @NotNull @Size(max = 50_000) String codeExamples,
            @NotNull @Size(max = 10_000) String refLinks,
            LocalDate publishDate) {}

    public record CourseSummary(Long id, String slug, String title, String description, Status status, int position) {
        static CourseSummary of(Course c) {
            return new CourseSummary(c.getId(), c.getSlug(), c.getTitle(), c.getDescription(), c.getStatus(), c.getPosition());
        }
    }

    public record PageOf<T>(List<T> items, int page, int totalPages, long total) {}

    public record LessonSummary(Long id, String title, int lessonNumber, Difficulty difficulty, int durationMinutes,
                                Status status, LocalDate publishDate, String courseSlug, String courseTitle) {
        static LessonSummary of(Lesson l, Course c) {
            return new LessonSummary(l.getId(), l.getTitle(), l.getLessonNumber(), l.getDifficulty(),
                    l.getDurationMinutes(), l.getStatus(), l.getPublishDate(), c.getSlug(), c.getTitle());
        }
    }

    public record ModuleView(Long id, String title, int position, List<LessonSummary> lessons) {}

    public record CourseDetail(CourseSummary course, List<ModuleView> modules) {}

    public record LessonDetail(Long id, Long moduleId, Long courseId, String courseSlug, String courseTitle,
                               String title, String description, int lessonNumber, Difficulty difficulty,
                               int durationMinutes, String youtubeId, String theory, String codeExamples,
                               String refLinks, LocalDate publishDate, Status status,
                               String visualizerUrl, String visualizerName, Long previousId, Long nextId) {}
}
