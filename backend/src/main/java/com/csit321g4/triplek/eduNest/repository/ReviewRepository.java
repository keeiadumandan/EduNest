package com.csit321g4.triplek.eduNest.repository;

import com.csit321g4.triplek.eduNest.entity.Review;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ReviewRepository extends JpaRepository<Review, Integer> {
    List<Review> findByDorm_DormIdOrderByCreatedAtDesc(Integer dormId);

    List<Review> findByStudent_StudentIdOrderByCreatedAtDesc(Integer studentId);

    List<Review> findByDorm_DormIdIn(List<Integer> dormIds);

    void deleteAllByStudent_StudentId(Integer studentId);
}
