package com.csit321g4.triplek.eduNest.dto.ai;

import com.csit321g4.triplek.eduNest.dto.DormDetailsResponse;

import java.math.BigDecimal;
import java.util.List;

public record AiRecommendation(
        DormDetailsResponse dorm,
        BigDecimal matchScore,
        String reason,
        List<String> highlights,
        List<String> concerns
) {
}
