package com.genaiacademy.content;

import java.time.LocalDate;
import java.util.List;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface LessonRepository extends JpaRepository<Lesson, Long> {
    @Query("""
        select l from Lesson l join fetch l.module m join fetch m.course c
        where l.status = com.genaiacademy.content.Status.PUBLISHED and c.status = com.genaiacademy.content.Status.PUBLISHED and l.publishDate <= :today
        order by l.publishDate desc, l.id desc""")
    List<Lesson> latest(LocalDate today, Pageable page);

    @Query("""
        select l from Lesson l join fetch l.module m
        where m.course.id = :courseId order by m.position, m.id, l.lessonNumber, l.id""")
    List<Lesson> inCourse(Long courseId);
}
