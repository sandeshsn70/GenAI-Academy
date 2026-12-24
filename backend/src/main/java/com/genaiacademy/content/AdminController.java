package com.genaiacademy.content;

import com.genaiacademy.content.Dtos.*;
import jakarta.validation.Valid;
import java.io.IOException;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

/** Every route here requires ROLE_ADMIN (see SecurityConfig). */
@RestController
@RequestMapping("/api/v1/admin")
public class AdminController {
    private final ContentService service;

    AdminController(ContentService service) {
        this.service = service;
    }

    @GetMapping("/courses")
    PageOf<CourseSummary> courses(@RequestParam(defaultValue = "0") int page,
                                  @RequestParam(defaultValue = "100") int size) {
        return service.listCourses("", page, size, true);
    }

    @GetMapping("/courses/{id}")
    CourseDetail course(@PathVariable Long id) {
        return service.adminCourse(id);
    }

    @PostMapping("/courses") @ResponseStatus(HttpStatus.CREATED)
    CourseSummary createCourse(@Valid @RequestBody CourseRequest r) {
        return service.saveCourse(null, r);
    }

    @PutMapping("/courses/{id}")
    CourseSummary updateCourse(@PathVariable Long id, @Valid @RequestBody CourseRequest r) {
        return service.saveCourse(id, r);
    }

    @DeleteMapping("/courses/{id}") @ResponseStatus(HttpStatus.NO_CONTENT)
    void deleteCourse(@PathVariable Long id) {
        service.deleteCourse(id);
    }

    @PostMapping("/courses/{id}/modules") @ResponseStatus(HttpStatus.CREATED)
    Map<String, Long> createModule(@PathVariable Long id, @Valid @RequestBody ModuleRequest r) {
        return Map.of("id", service.createModule(id, r));
    }

    @PutMapping("/modules/{id}") @ResponseStatus(HttpStatus.NO_CONTENT)
    void updateModule(@PathVariable Long id, @Valid @RequestBody ModuleRequest r) {
        service.updateModule(id, r);
    }

    @DeleteMapping("/modules/{id}") @ResponseStatus(HttpStatus.NO_CONTENT)
    void deleteModule(@PathVariable Long id) {
        service.deleteModule(id);
    }

    @PostMapping("/modules/{id}/lessons") @ResponseStatus(HttpStatus.CREATED)
    Map<String, Long> createLesson(@PathVariable Long id, @Valid @RequestBody LessonRequest r) {
        return Map.of("id", service.createLesson(id, r));
    }

    @GetMapping("/lessons/{id}")
    LessonDetail preview(@PathVariable Long id) {
        return service.lesson(id, true);
    }

    @PutMapping("/lessons/{id}") @ResponseStatus(HttpStatus.NO_CONTENT)
    void updateLesson(@PathVariable Long id, @Valid @RequestBody LessonRequest r) {
        service.updateLesson(id, r);
    }

    @DeleteMapping("/lessons/{id}") @ResponseStatus(HttpStatus.NO_CONTENT)
    void deleteLesson(@PathVariable Long id) {
        service.deleteLesson(id);
    }

    @PostMapping("/lessons/{id}/publish") @ResponseStatus(HttpStatus.NO_CONTENT)
    void publish(@PathVariable Long id) {
        service.setStatus(id, Status.PUBLISHED);
    }

    @PostMapping("/lessons/{id}/unpublish") @ResponseStatus(HttpStatus.NO_CONTENT)
    void unpublish(@PathVariable Long id) {
        service.setStatus(id, Status.DRAFT);
    }

    @PostMapping("/lessons/{id}/visualizer") @ResponseStatus(HttpStatus.NO_CONTENT)
    void upload(@PathVariable Long id, @RequestParam("file") MultipartFile file) throws IOException {
        service.uploadVisualizer(id, file.getOriginalFilename(), file.getBytes());
    }

    @DeleteMapping("/lessons/{id}/visualizer") @ResponseStatus(HttpStatus.NO_CONTENT)
    void removeVisualizer(@PathVariable Long id) {
        service.removeVisualizer(id);
    }
}
