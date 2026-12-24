package com.genaiacademy.content;

import com.genaiacademy.common.ApiException;
import com.genaiacademy.config.AppProperties;
import com.genaiacademy.content.Dtos.*;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.*;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

@Service
@Transactional
public class ContentService {
    private final CourseRepository courses;
    private final ModuleRepository modules;
    private final LessonRepository lessons;
    private final AssetRepository assets;
    private final StorageService storage;
    private final PreviewTokens tokens;
    private final AppProperties props;

    ContentService(CourseRepository courses, ModuleRepository modules, LessonRepository lessons,
                   AssetRepository assets, StorageService storage, PreviewTokens tokens, AppProperties props) {
        this.courses = courses;
        this.modules = modules;
        this.lessons = lessons;
        this.assets = assets;
        this.storage = storage;
        this.tokens = tokens;
        this.props = props;
    }

    LocalDate today() {
        return LocalDate.now(ZoneId.of(props.timeZone()));
    }

    private boolean isLive(Lesson l) {
        return l.getStatus() == Status.PUBLISHED && l.getModule().getCourse().getStatus() == Status.PUBLISHED
                && l.getPublishDate() != null && !l.getPublishDate().isAfter(today());
    }

    // ---- reading ----

    @Transactional(readOnly = true)
    public PageOf<CourseSummary> listCourses(String q, int page, int size, boolean includeDrafts) {
        var request = PageRequest.of(Math.max(page, 0), Math.clamp(size, 1, 100), Sort.by("position", "id"));
        var result = includeDrafts ? courses.findAll(request) : courses.searchPublished(q == null ? "" : q, request);
        return new PageOf<>(result.map(CourseSummary::of).getContent(), result.getNumber(),
                result.getTotalPages(), result.getTotalElements());
    }

    @Transactional(readOnly = true)
    public CourseDetail publicCourse(String slug) {
        Course c = courses.findBySlug(slug).filter(x -> x.getStatus() == Status.PUBLISHED)
                .orElseThrow(() -> ApiException.notFound("Course"));
        return detail(c, false);
    }

    @Transactional(readOnly = true)
    public CourseDetail adminCourse(Long id) {
        return detail(course(id), true);
    }

    private CourseDetail detail(Course c, boolean includeDrafts) {
        List<Lesson> all = lessons.inCourse(c.getId());
        var views = modules.findByCourseIdOrderByPositionAscIdAsc(c.getId()).stream()
                .map(m -> new ModuleView(m.getId(), m.getTitle(), m.getPosition(), all.stream()
                        .filter(l -> l.getModule().getId().equals(m.getId()))
                        .filter(l -> includeDrafts || isLive(l))
                        .map(l -> LessonSummary.of(l, c)).toList()))
                .toList();
        return new CourseDetail(CourseSummary.of(c), views);
    }

    @Transactional(readOnly = true)
    public List<LessonSummary> latest(int limit) {
        return lessons.latest(today(), PageRequest.of(0, Math.clamp(limit, 1, 20))).stream()
                .map(l -> LessonSummary.of(l, l.getModule().getCourse())).toList();
    }

    @Transactional(readOnly = true)
    public LessonDetail lesson(Long id, boolean preview) {
        Lesson l = lessonEntity(id);
        if (!preview && !isLive(l)) throw ApiException.notFound("Lesson");
        Course c = l.getModule().getCourse();
        List<Long> order = lessons.inCourse(c.getId()).stream()
                .filter(x -> preview || isLive(x)).map(Lesson::getId).toList();
        int i = order.indexOf(l.getId());
        var asset = assets.findByLessonId(id).orElse(null);
        String url = null;
        if (asset != null) {
            url = props.contentBaseUrl() + "/content/" + asset.getId();
            if (preview) url += "?token=" + tokens.issue(asset.getId());
        }
        return new LessonDetail(l.getId(), l.getModule().getId(), c.getId(), c.getSlug(), c.getTitle(), l.getTitle(),
                l.getDescription(), l.getLessonNumber(), l.getDifficulty(), l.getDurationMinutes(), l.getYoutubeId(),
                l.getTheory(), l.getCodeExamples(), l.getRefLinks(), l.getPublishDate(), l.getStatus(), url,
                asset == null ? null : asset.getOriginalName(),
                i > 0 ? order.get(i - 1) : null,
                i >= 0 && i < order.size() - 1 ? order.get(i + 1) : null);
    }

    @Transactional(readOnly = true)
    public byte[] visualizer(UUID assetId, String token) {
        LessonAsset a = assets.findById(assetId).orElseThrow(() -> ApiException.notFound("Content"));
        if (!isLive(a.getLesson()) && !tokens.valid(assetId, token)) throw ApiException.notFound("Content");
        return storage.get(a.getStorageKey());
    }

    // ---- admin writes ----

    public CourseSummary saveCourse(Long id, CourseRequest r) {
        Course c = id == null ? new Course() : course(id);
        c.setSlug(r.slug());
        c.setTitle(r.title().trim());
        c.setDescription(r.description());
        c.setStatus(r.status());
        c.setPosition(r.position());
        return CourseSummary.of(courses.saveAndFlush(c));
    }

    public void deleteCourse(Long id) {
        Course c = course(id);
        deleteAfterCommit(assets.keysForCourse(id));
        courses.delete(c);
    }

    public Long createModule(Long courseId, ModuleRequest r) {
        CourseModule m = new CourseModule();
        m.setCourse(course(courseId));
        m.setTitle(r.title().trim());
        m.setPosition(r.position());
        return modules.save(m).getId();
    }

    public void updateModule(Long id, ModuleRequest r) {
        CourseModule m = module(id);
        m.setTitle(r.title().trim());
        m.setPosition(r.position());
    }

    public void deleteModule(Long id) {
        CourseModule m = module(id);
        deleteAfterCommit(assets.keysForModule(id));
        modules.delete(m);
    }

    public Long createLesson(Long moduleId, LessonRequest r) {
        Lesson l = new Lesson();
        l.setModule(module(moduleId));
        apply(l, r);
        return lessons.save(l).getId();
    }

    public void updateLesson(Long id, LessonRequest r) {
        apply(lessonEntity(id), r);
    }

    private void apply(Lesson l, LessonRequest r) {
        l.setTitle(r.title().trim());
        l.setDescription(r.description());
        l.setLessonNumber(r.lessonNumber());
        l.setDifficulty(r.difficulty());
        l.setDurationMinutes(r.durationMinutes());
        l.setYoutubeId(YouTube.parseId(r.youtubeUrl()));
        l.setTheory(r.theory());
        l.setCodeExamples(r.codeExamples());
        l.setRefLinks(r.refLinks());
        l.setPublishDate(r.publishDate() == null && l.getStatus() == Status.PUBLISHED ? today() : r.publishDate());
    }

    public void setStatus(Long lessonId, Status status) {
        Lesson l = lessonEntity(lessonId);
        l.setStatus(status);
        if (status == Status.PUBLISHED && l.getPublishDate() == null) l.setPublishDate(today());
    }

    public void deleteLesson(Long id) {
        Lesson l = lessonEntity(id);
        assets.findByLessonId(id).ifPresent(a -> deleteAfterCommit(List.of(a.getStorageKey())));
        lessons.delete(l);
    }

    public void uploadVisualizer(Long lessonId, String fileName, byte[] data) {
        validateHtml(fileName, data);
        Lesson l = lessonEntity(lessonId);
        removeVisualizer(lessonId);
        assets.flush(); // the delete must reach the database before the unique lesson_id is reused
        LessonAsset a = new LessonAsset();
        a.setId(UUID.randomUUID()); // a new URL per upload, so caches never serve the old file
        a.setLesson(l);
        String name = fileName.replaceAll("[\\\\/\\p{Cntrl}]", "_");
        a.setOriginalName(name.substring(Math.max(0, name.length() - 255)));
        a.setStorageKey(a.getId() + ".html");
        a.setSizeBytes(data.length);
        storage.put(a.getStorageKey(), data);
        assets.save(a);
    }

    public void removeVisualizer(Long lessonId) {
        assets.findByLessonId(lessonId).ifPresent(a -> {
            deleteAfterCommit(List.of(a.getStorageKey()));
            assets.delete(a);
        });
    }

    private void validateHtml(String name, byte[] data) {
        if (name == null || !name.toLowerCase(Locale.ROOT).matches(".*\\.html?"))
            throw ApiException.badRequest("Only .html or .htm files are accepted");
        if (data.length == 0 || data.length > props.storage().maxHtmlBytes())
            throw ApiException.badRequest("File is empty or larger than " + props.storage().maxHtmlBytes() / 1024 + " KB");
        try {
            String text = StandardCharsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(data)).toString();
            if (text.indexOf('\0') >= 0 || !text.toLowerCase(Locale.ROOT).matches("(?s).*<(!doctype html|html|body|div|script|svg|canvas)\\b.*"))
                throw ApiException.badRequest("File does not look like HTML");
        } catch (CharacterCodingException e) {
            throw ApiException.badRequest("File must be UTF-8 text");
        }
    }

    private void deleteAfterCommit(List<String> keys) {
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override public void afterCommit() {
                keys.forEach(storage::delete);
            }
        });
    }

    private Course course(Long id) {
        return courses.findById(id).orElseThrow(() -> ApiException.notFound("Course"));
    }

    private CourseModule module(Long id) {
        return modules.findById(id).orElseThrow(() -> ApiException.notFound("Module"));
    }

    private Lesson lessonEntity(Long id) {
        return lessons.findById(id).orElseThrow(() -> ApiException.notFound("Lesson"));
    }
}
