package com.csit321g4.triplek.eduNest.repository;

import com.csit321g4.triplek.eduNest.entity.SavedDorm;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface SavedDormRepository extends JpaRepository<SavedDorm, Integer> {
    List<SavedDorm> findAllByStudent_StudentIdOrderBySavedAtDesc(Integer studentId);

    Optional<SavedDorm> findByStudent_StudentIdAndDorm_DormId(Integer studentId, Integer dormId);

    void deleteAllByDorm_DormId(Integer dormId);

    void deleteAllByStudent_StudentId(Integer studentId);
}
