package com.csit321g4.triplek.eduNest.repository;

import com.csit321g4.triplek.eduNest.entity.StudyLog;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface StudyLogRepository extends JpaRepository<StudyLog, Integer> {
    List<StudyLog> findByStudent_StudentIdOrderByStudyDateDescStudyLogIdDesc(Integer studentId);

    void deleteAllByStudent_StudentId(Integer studentId);
}
