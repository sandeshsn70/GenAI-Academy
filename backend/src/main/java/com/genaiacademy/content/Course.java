package com.genaiacademy.content;

import jakarta.persistence.*;
import java.time.Instant;
import lombok.Getter;
import lombok.Setter;

@Entity @Table(name = "courses") @Getter @Setter
public class Course {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    private String slug;
    private String title;
    private String description = "";
    @Enumerated(EnumType.STRING) private Status status = Status.DRAFT;
    private int position;
    @Column(updatable = false) private Instant createdAt = Instant.now();
}
