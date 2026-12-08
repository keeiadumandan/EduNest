package com.csit321g4.triplek.eduNest.repository;

import com.csit321g4.triplek.eduNest.entity.StudentPreference;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface StudentPreferenceRepository extends JpaRepository<StudentPreference, Integer> {
    List<StudentPreference> findByStudent_StudentIdOrderByUpdatedAtDesc(Integer studentId);

    void deleteAllByStudent_StudentId(Integer studentId);
}