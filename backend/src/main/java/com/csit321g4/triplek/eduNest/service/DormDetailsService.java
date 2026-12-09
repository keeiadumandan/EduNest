package com.csit321g4.triplek.eduNest.service;

import com.csit321g4.triplek.eduNest.dto.DormDetailsResponse;
import com.csit321g4.triplek.eduNest.entity.Dorm;
import com.csit321g4.triplek.eduNest.entity.DormFeature;
import com.csit321g4.triplek.eduNest.entity.StudySpace;
import com.csit321g4.triplek.eduNest.repository.DormFeatureRepository;
import com.csit321g4.triplek.eduNest.repository.StudySpaceRepository;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class DormDetailsService {

    private final DormFeatureRepository dormFeatureRepository;
    private final StudySpaceRepository studySpaceRepository;

    public DormDetailsService(
            DormFeatureRepository dormFeatureRepository,
            StudySpaceRepository studySpaceRepository
    ) {
        this.dormFeatureRepository = dormFeatureRepository;
        this.studySpaceRepository = studySpaceRepository;
    }

    public Map<Integer, DormDetailsResponse> toResponses(List<Dorm> dorms) {
        if (dorms.isEmpty()) {
            return Map.of();
        }

        List<Integer> dormIds = dorms.stream().map(Dorm::getDormId).toList();
        Map<Integer, Set<String>> amenitiesByDorm = dorms.stream()
                .collect(Collectors.toMap(Dorm::getDormId, dorm -> new LinkedHashSet<>()));

        List<DormFeature> features = dormFeatureRepository.findByDorm_DormIdIn(dormIds);
        for (DormFeature dormFeature : features) {
            if (dormFeature.getDorm() != null && dormFeature.getFeature() != null
                    && dormFeature.getFeature().getFeatureName() != null) {
                amenitiesByDorm.get(dormFeature.getDorm().getDormId())
                        .add(dormFeature.getFeature().getFeatureName());
            }
        }

        List<StudySpace> studySpaces = studySpaceRepository.findByDorm_DormIdIn(dormIds);
        for (StudySpace studySpace : studySpaces) {
            if (studySpace.getDorm() == null || studySpace.getSpaceType() == null) {
                continue;
            }
            StringBuilder description = new StringBuilder(studySpace.getSpaceType());
            if (studySpace.getCapacity() != null) {
                description.append(" (capacity ").append(studySpace.getCapacity()).append(')');
            }
            if (Boolean.TRUE.equals(studySpace.getIs24h())) {
                description.append(" — open 24 hours");
            }
            amenitiesByDorm.get(studySpace.getDorm().getDormId()).add(description.toString());
        }

        return dorms.stream().collect(Collectors.toMap(
                Dorm::getDormId,
                dorm -> {
                    List<String> amenities = new ArrayList<>(amenitiesByDorm.get(dorm.getDormId()));
                    return new DormDetailsResponse(
                            dorm.getDormId(),
                            dorm.getName(),
                            dorm.getAddress(),
                            dorm.getBasePrice(),
                            dorm.getDistanceToCampusKm(),
                            dorm.getOverallNoiseLevel(),
                            amenities,
                            dorm.getImageUrl()
                    );
                },
                (first, second) -> first
        ));
    }
}
