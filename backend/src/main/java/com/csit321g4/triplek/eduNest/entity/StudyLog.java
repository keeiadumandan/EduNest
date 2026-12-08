package com.csit321g4.triplek.eduNest.entity;

import jakarta.persistence.*;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "study_log")
@Data
public class StudyLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer studyLogId;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "student_id", nullable = false)
    private Student student;

    @Column(nullable = false, length = 120)
    private String subject;

    @Column(nullable = false, precision = 5, scale = 2)
    private BigDecimal hours;

    @Column(precision = 3, scale = 2)
    private BigDecimal gpa;

    @Column(nullable = false)
    private LocalDate studyDate;
}
