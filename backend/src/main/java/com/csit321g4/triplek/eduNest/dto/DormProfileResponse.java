package com.csit321g4.triplek.eduNest.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/** Everything the dorm details screen needs, in one response. */
public record DormProfileResponse(
        DormDetailsResponse dorm,
        Integer ownerId,
        String contactEmail,
        BigDecimal latitude,
        BigDecimal longitude,
        int reviewCount,
        Double averageNoiseRating,
        Double averageStudyFriendlyRating,
        List<RoomSummary> rooms,
        List<ReviewSummary> recentReviews
) {
    public record RoomSummary(Integer roomId, String roomNumber, Integer capacity, BigDecimal monthlyPrice, String occupancyStatus) {
    }

    public record ReviewSummary(
            Integer reviewId,
            String studentName,
            Integer rating,
            Integer noiseRating,
            Integer internetSpeedRating,
            Integer studyFriendlyRating,
            String comment,
            LocalDateTime createdAt
    ) {
    }
}
