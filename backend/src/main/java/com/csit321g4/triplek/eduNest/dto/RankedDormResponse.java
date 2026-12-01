package com.csit321g4.triplek.eduNest.dto;

import java.math.BigDecimal;

public record RankedDormResponse(DormDetailsResponse dorm, BigDecimal matchScore) {
}
