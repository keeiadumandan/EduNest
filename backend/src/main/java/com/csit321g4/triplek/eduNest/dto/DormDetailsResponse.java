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
        List<String> amenities,
        String imageUrl
) {
    public DormDetailsResponse(
            Integer dormId,
            String name,
            String address,
            BigDecimal basePrice,
            BigDecimal distanceToCampusKm,
            String overallNoiseLevel,
            List<String> amenities
    ) {
        this(dormId, name, address, basePrice, distanceToCampusKm, overallNoiseLevel, amenities, null);
    }
}
