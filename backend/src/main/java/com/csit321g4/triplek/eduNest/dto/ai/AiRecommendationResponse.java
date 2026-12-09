package com.csit321g4.triplek.eduNest.dto.ai;

import java.util.List;

public record AiRecommendationResponse(
        String summary,
        List<AiRecommendation> recommendations,
        boolean aiGenerated
) {
}
