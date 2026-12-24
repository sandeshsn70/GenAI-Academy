package com.genaiacademy.content;

import jakarta.persistence.*;
import java.time.LocalDate;
import lombok.Getter;
import lombok.Setter;

@Entity @Table(name = "lessons") @Getter @Setter
public class Lesson {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "module_id") private CourseModule module;
    private String title;
    private String description = "";
    private int lessonNumber;
    @Enumerated(EnumType.STRING) private Difficulty difficulty = Difficulty.BEGINNER;
    private int durationMinutes = 15;
    private String youtubeId;
    private String theory = "";
    private String codeExamples = "";
    private String refLinks = "";
    private LocalDate publishDate;
    @Enumerated(EnumType.STRING) private Status status = Status.DRAFT;
}
