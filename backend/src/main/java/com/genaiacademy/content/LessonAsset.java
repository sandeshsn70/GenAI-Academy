package com.genaiacademy.content;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;
import lombok.Getter;
import lombok.Setter;

@Entity @Table(name = "lesson_assets") @Getter @Setter
public class LessonAsset {
    @Id private UUID id;
    @OneToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "lesson_id") private Lesson lesson;
    private String originalName;
    private String storageKey;
    private long sizeBytes;
    private Instant uploadedAt = Instant.now();
}
