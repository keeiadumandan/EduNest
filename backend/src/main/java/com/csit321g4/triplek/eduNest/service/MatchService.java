package com.csit321g4.triplek.eduNest.service;

import com.csit321g4.triplek.eduNest.dto.RankedDormResponse;
import com.csit321g4.triplek.eduNest.entity.Dorm;
import com.csit321g4.triplek.eduNest.entity.StudentPreference;
import com.csit321g4.triplek.eduNest.entity.StudySpace;
import com.csit321g4.triplek.eduNest.repository.DormRepository;
import com.csit321g4.triplek.eduNest.repository.StudentPreferenceRepository;
import com.csit321g4.triplek.eduNest.repository.StudySpaceRepository;
import org.springframework.stereotype.Service;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class MatchService {

    private final StudentPreferenceRepository preferenceRepository;
    private final DormRepository dormRepository;
    private final StudySpaceRepository studySpaceRepository;
    private final DormDetailsService dormDetailsService;

    public MatchService(
            StudentPreferenceRepository preferenceRepository,
            DormRepository dormRepository,
            StudySpaceRepository studySpaceRepository,
            DormDetailsService dormDetailsService
    ) {
        this.preferenceRepository = preferenceRepository;
        this.dormRepository = dormRepository;
        this.studySpaceRepository = studySpaceRepository;
        this.dormDetailsService = dormDetailsService;
    }

    @Transactional(readOnly = true)
    public List<RankedDormResponse> getRankedDorms(Integer studentId) {
        StudentPreference preference = preferenceRepository
                .findByStudent_StudentIdOrderByUpdatedAtDesc(studentId)
                .stream()
                .findFirst()
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Set your preferences before requesting dorm matches"
                ));

        List<Dorm> dorms = dormRepository.findAll();
        if (dorms.isEmpty()) {
            return List.of();
        }

        List<Integer> dormIds = dorms.stream().map(Dorm::getDormId).toList();
        Set<Integer> dormsWithStudySpaces = studySpaceRepository.findByDorm_DormIdIn(dormIds)
                .stream()
                .map(StudySpace::getDorm)
                .filter(dorm -> dorm != null)
                .map(Dorm::getDormId)
                .collect(Collectors.toSet());
        var details = dormDetailsService.toResponses(dorms);

        return dorms.stream()
                .map(dorm -> new RankedDormResponse(
                        details.get(dorm.getDormId()),
                        calculateScore(preference, dorm, dormsWithStudySpaces.contains(dorm.getDormId()))
                ))
                .sorted(Comparator
                        .comparing(RankedDormResponse::matchScore, Comparator.reverseOrder())
                        .thenComparing(
                                match -> match.dorm().basePrice(),
                                Comparator.nullsLast(Comparator.naturalOrder())
                        )
                        .thenComparing(
                                match -> match.dorm().distanceToCampusKm(),
                                Comparator.nullsLast(Comparator.naturalOrder())
                        ))
                .toList();
    }

    /** Ids of the given dorms that have at least one shared study space. */
    @Transactional(readOnly = true)
    public Set<Integer> dormIdsWithStudySpaces(List<Integer> dormIds) {
        if (dormIds.isEmpty()) {
            return Set.of();
        }
        return studySpaceRepository.findByDorm_DormIdIn(dormIds).stream()
                .map(StudySpace::getDorm)
                .filter(dorm -> dorm != null)
                .map(Dorm::getDormId)
                .collect(Collectors.toSet());
    }

    /** Same score as the ranked list, or empty when the preference has no usable criteria. */
    public java.util.Optional<BigDecimal> scoreFor(StudentPreference preference, Dorm dorm, boolean hasStudySpace) {
        if (!hasCriteria(preference)) {
            return java.util.Optional.empty();
        }
        return java.util.Optional.of(calculateScore(preference, dorm, hasStudySpace));
    }

    private boolean hasCriteria(StudentPreference preference) {
        return (preference.getBudgetMax() != null && preference.getBudgetMax().compareTo(BigDecimal.ZERO) > 0)
                || (preference.getMaxDistanceKm() != null && preference.getMaxDistanceKm().compareTo(BigDecimal.ZERO) > 0)
                || (preference.getPreferredNoiseLevel() != null && !preference.getPreferredNoiseLevel().isBlank())
                || Boolean.TRUE.equals(preference.getNeedsSharedStudySpace());
    }

    private BigDecimal calculateScore(
            StudentPreference preference,
            Dorm dorm,
            boolean hasStudySpace
    ) {
        double weightedScore = 0;
        int totalWeight = 0;

        if (preference.getBudgetMax() != null && preference.getBudgetMax().compareTo(BigDecimal.ZERO) > 0) {
            weightedScore += ratioScore(preference.getBudgetMax(), dorm.getBasePrice()) * 40;
            totalWeight += 40;
        }
        if (preference.getMaxDistanceKm() != null
                && preference.getMaxDistanceKm().compareTo(BigDecimal.ZERO) > 0) {
            weightedScore += ratioScore(preference.getMaxDistanceKm(), dorm.getDistanceToCampusKm()) * 30;
            totalWeight += 30;
        }
        if (preference.getPreferredNoiseLevel() != null && !preference.getPreferredNoiseLevel().isBlank()) {
            weightedScore += noiseScore(preference.getPreferredNoiseLevel(), dorm.getOverallNoiseLevel()) * 20;
            totalWeight += 20;
        }
        if (Boolean.TRUE.equals(preference.getNeedsSharedStudySpace())) {
            weightedScore += (hasStudySpace ? 1 : 0) * 10;
            totalWeight += 10;
        }

        if (totalWeight == 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Add a budget, maximum distance, noise preference, or study-space requirement"
            );
        }

        return BigDecimal.valueOf(weightedScore / totalWeight * 100)
                .setScale(2, RoundingMode.HALF_UP);
    }

    private double ratioScore(BigDecimal preferredMaximum, BigDecimal actual) {
        if (actual == null || actual.compareTo(BigDecimal.ZERO) < 0) {
            return 0;
        }
        if (actual.compareTo(preferredMaximum) <= 0 || actual.compareTo(BigDecimal.ZERO) == 0) {
            return 1;
        }
        return preferredMaximum.doubleValue() / actual.doubleValue();
    }

    private double noiseScore(String preferred, String actual) {
        List<String> levels = List.of("SILENT", "QUIET", "MODERATE", "LOUD");
        int preferredIndex = levels.indexOf(preferred.trim().toUpperCase(Locale.ROOT));
        int actualIndex = actual == null ? -1 : levels.indexOf(actual.trim().toUpperCase(Locale.ROOT));
        if (preferredIndex < 0 || actualIndex < 0) {
            return 0;
        }
        return Math.max(0, 1 - Math.abs(preferredIndex - actualIndex) / 3.0);
    }
}