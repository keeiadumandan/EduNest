package com.csit321g4.triplek.eduNest.repository;

import com.csit321g4.triplek.eduNest.entity.Dorm;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface DormRepository extends JpaRepository<Dorm, Integer> {
    boolean existsByOwner_StudentId(Integer ownerId);

    List<Dorm> findAllByOwnerIsNull();
}