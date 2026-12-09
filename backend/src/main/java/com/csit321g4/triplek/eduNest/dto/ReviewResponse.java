package com.csit321g4.triplek.eduNest.dto;

import java.time.LocalDateTime;

public record ReviewResponse(
        Integer reviewId,
        Integer dormId,
        String studentFirstName,
        String dormName,
        Integer rating,
        Integer noiseRating,
        Integer internetSpeedRating,
        String comment,
        LocalDateTime createdAt
) {
}
