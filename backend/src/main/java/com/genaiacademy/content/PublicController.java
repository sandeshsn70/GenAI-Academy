package com.genaiacademy.content;

import com.genaiacademy.config.AppProperties;
import com.genaiacademy.content.Dtos.*;
import java.util.List;
import java.util.UUID;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
public class PublicController {
    private final ContentService service;
    private final String csp;

    PublicController(ContentService service, AppProperties props) {
        this.service = service;
        String cdn = "https://cdnjs.cloudflare.com https://cdn.jsdelivr.net";
        // "sandbox" without allow-same-origin gives the page an opaque origin, even if opened directly.
        this.csp = "sandbox allow-scripts; default-src 'none'; "
                + "script-src 'unsafe-inline' 'unsafe-eval' " + cdn + "; "
                + "style-src 'unsafe-inline' https://fonts.googleapis.com " + cdn + "; "
                + "font-src data: https://fonts.gstatic.com " + cdn + "; "
                + "img-src data: blob: https:; media-src data: blob:; connect-src 'none'; form-action 'none'; "
                + "frame-ancestors " + String.join(" ", props.corsOrigins());
    }

    @GetMapping("/api/v1/courses")
    PageOf<CourseSummary> courses(@RequestParam(defaultValue = "") String q,
                                  @RequestParam(defaultValue = "0") int page,
                                  @RequestParam(defaultValue = "12") int size) {
        return service.listCourses(q, page, size, false);
    }

    @GetMapping("/api/v1/courses/{slug}")
    CourseDetail course(@PathVariable String slug) {
        return service.publicCourse(slug);
    }

    @GetMapping("/api/v1/lessons/latest")
    List<LessonSummary> latest(@RequestParam(defaultValue = "6") int limit) {
        return service.latest(limit);
    }

    @GetMapping("/api/v1/lessons/{id}")
    LessonDetail lesson(@PathVariable Long id) {
        return service.lesson(id, false);
    }

    @GetMapping("/content/{assetId}")
    ResponseEntity<byte[]> visualizer(@PathVariable UUID assetId, @RequestParam(required = false) String token) {
        byte[] body = service.visualizer(assetId, token);
        return ResponseEntity.ok()
                .header("Content-Type", "text/html; charset=utf-8")
                .header("Content-Security-Policy", csp)
                .header("X-Content-Type-Options", "nosniff")
                .header("Referrer-Policy", "no-referrer")
                .header("Permissions-Policy", "camera=(), microphone=(), geolocation=(), payment=()")
                // Short, so unpublishing takes effect quickly.
                .cacheControl(CacheControl.maxAge(java.time.Duration.ofSeconds(60)))
                .body(body);
    }
}
