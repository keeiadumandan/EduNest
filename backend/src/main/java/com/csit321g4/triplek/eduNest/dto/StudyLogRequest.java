package com.csit321g4.triplek.eduNest.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public record StudyLogRequest(String subject, BigDecimal hours, BigDecimal gpa, LocalDate studyDate) {
}
