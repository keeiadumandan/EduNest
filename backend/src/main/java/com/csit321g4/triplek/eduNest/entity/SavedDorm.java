package com.csit321g4.triplek.eduNest.entity;

import jakarta.persistence.*;
import lombok.Data;

import java.time.LocalDateTime;

@Entity
@Table(
        name = "saved_dorm",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_saved_dorm_student_dorm",
                columnNames = {"student_id", "dorm_id"}
        )
)
@Data
public class SavedDorm {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer savedDormId;

    @ManyToOne(optional = false)
    @JoinColumn(name = "student_id", nullable = false)
    private Student student;

    @ManyToOne(optional = false)
    @JoinColumn(name = "dorm_id", nullable = false)
    private Dorm dorm;

    private LocalDateTime savedAt;

    @PrePersist
    protected void onCreate() {
        if (savedAt == null) {
            savedAt = LocalDateTime.now();
        }
    }
}
