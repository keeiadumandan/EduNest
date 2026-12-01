package com.csit321g4.triplek.eduNest.repository;

import com.csit321g4.triplek.eduNest.entity.StudySpace;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface StudySpaceRepository extends JpaRepository<StudySpace, Integer> {
    List<StudySpace> findByDorm_DormIdIn(List<Integer> dormIds);
}