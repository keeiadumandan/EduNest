package com.csit321g4.triplek.eduNest.dto.ai;

import java.util.List;

public record ReviewAnalysisResponse(
        Integer dormId,
        String dormName,
        int reviewCount,
        Double averageNoiseRating,
        Double averageStudyFriendlyRating,
        String sentiment,
        String summary,
        List<String> pros,
        List<String> cons,
        List<String> themes,
        boolean aiGenerated
) {
}
