package com.csit321g4.triplek.eduNest.repository;

import com.csit321g4.triplek.eduNest.entity.Match;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MatchRepository extends JpaRepository<Match, Integer> {
    void deleteAllByStudent_StudentId(Integer studentId);
}