package com.csit321g4.triplek.eduNest.dto;

import java.math.BigDecimal;
import java.util.List;

public record DormDetailsResponse(
        Integer dormId,
        String name,
        String address,
        BigDecimal basePrice,
        BigDecimal distanceToCampusKm,
        String overallNoiseLevel,
        List<String> amenities
) {
}
