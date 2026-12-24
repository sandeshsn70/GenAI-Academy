package com.genaiacademy.content;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface AssetRepository extends JpaRepository<LessonAsset, UUID> {
    Optional<LessonAsset> findByLessonId(Long lessonId);

    @Query("select a.storageKey from LessonAsset a where a.lesson.module.course.id = :courseId")
    List<String> keysForCourse(Long courseId);

    @Query("select a.storageKey from LessonAsset a where a.lesson.module.id = :moduleId")
    List<String> keysForModule(Long moduleId);
}
