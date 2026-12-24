package com.genaiacademy.content;

import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface CourseRepository extends JpaRepository<Course, Long> {
    @Query("select c from Course c where c.status = com.genaiacademy.content.Status.PUBLISHED and lower(c.title) like lower(concat('%', :q, '%'))")
    Page<Course> searchPublished(String q, Pageable page);

    Optional<Course> findBySlug(String slug);
}
