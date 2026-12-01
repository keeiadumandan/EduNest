package com.csit321g4.triplek.eduNest.service;

import com.csit321g4.triplek.eduNest.dto.DormDetailsResponse;
import com.csit321g4.triplek.eduNest.entity.Dorm;
import com.csit321g4.triplek.eduNest.entity.StudentPreference;
import com.csit321g4.triplek.eduNest.repository.DormRepository;
import com.csit321g4.triplek.eduNest.repository.StudentPreferenceRepository;
import com.csit321g4.triplek.eduNest.repository.StudySpaceRepository;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class MatchServiceTest {

    @Test
    void ranksDormsUsingBudgetDistanceAndNoisePreferences() {
        StudentPreference preference = new StudentPreference();
        preference.setBudgetMax(new BigDecimal("1000"));
        preference.setMaxDistanceKm(new BigDecimal("10"));
        preference.setPreferredNoiseLevel("QUIET");

        Dorm closeQuietDorm = dorm(1, "500", "2", "QUIET");
        Dorm expensiveLoudDorm = dorm(2, "2000", "20", "LOUD");

        StudentPreferenceRepository preferenceRepository = mock(StudentPreferenceRepository.class);
        DormRepository dormRepository = mock(DormRepository.class);
        StudySpaceRepository studySpaceRepository = mock(StudySpaceRepository.class);
        DormDetailsService dormDetailsService = mock(DormDetailsService.class);

        when(preferenceRepository.findByStudent_StudentIdOrderByUpdatedAtDesc(7))
                .thenReturn(List.of(preference));
        when(dormRepository.findAll()).thenReturn(List.of(expensiveLoudDorm, closeQuietDorm));
        when(studySpaceRepository.findByDorm_DormIdIn(List.of(2, 1))).thenReturn(List.of());
        when(dormDetailsService.toResponses(List.of(expensiveLoudDorm, closeQuietDorm)))
                .thenReturn(Map.of(
                        1, new DormDetailsResponse(1, "Quiet", "Near", closeQuietDorm.getBasePrice(),
                                closeQuietDorm.getDistanceToCampusKm(), "QUIET", List.of()),
                        2, new DormDetailsResponse(2, "Loud", "Far", expensiveLoudDorm.getBasePrice(),
                                expensiveLoudDorm.getDistanceToCampusKm(), "LOUD", List.of())
                ));

        MatchService service = new MatchService(
                preferenceRepository,
                dormRepository,
                studySpaceRepository,
                dormDetailsService
        );

        var matches = service.getRankedDorms(7);

        assertEquals(2, matches.size());
        assertEquals(1, matches.get(0).dorm().dormId());
        assertTrue(matches.get(0).matchScore().compareTo(matches.get(1).matchScore()) > 0);
        assertEquals(new BigDecimal("100.00"), matches.get(0).matchScore());
    }

    private Dorm dorm(Integer id, String price, String distance, String noise) {
        Dorm dorm = new Dorm();
        dorm.setDormId(id);
        dorm.setName("Dorm " + id);
        dorm.setBasePrice(new BigDecimal(price));
        dorm.setDistanceToCampusKm(new BigDecimal(distance));
        dorm.setOverallNoiseLevel(noise);
        return dorm;
    }
}
