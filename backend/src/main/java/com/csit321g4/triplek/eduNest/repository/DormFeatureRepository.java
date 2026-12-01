package com.csit321g4.triplek.eduNest.repository;

import com.csit321g4.triplek.eduNest.entity.DormFeature;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface DormFeatureRepository extends JpaRepository<DormFeature, Integer> {
    List<DormFeature> findByDorm_DormIdIn(List<Integer> dormIds);
}