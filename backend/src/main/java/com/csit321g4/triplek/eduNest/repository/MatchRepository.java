package com.csit321g4.triplek.eduNest.repository;

import com.csit321g4.triplek.eduNest.entity.Match;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface MatchRepository extends JpaRepository<Match, Integer> {
    Optional<Match> findFirstByStudent_StudentIdAndDorm_DormId(Integer studentId, Integer dormId);

    void deleteAllByDorm_DormId(Integer dormId);

    void deleteAllByStudent_StudentId(Integer studentId);
}
