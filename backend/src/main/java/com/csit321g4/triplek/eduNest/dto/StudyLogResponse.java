package com.csit321g4.triplek.eduNest.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public record StudyLogResponse(
        Integer studyLogId,
        String subject,
        BigDecimal hours,
        BigDecimal gpa,
        LocalDate studyDate
) {
}
