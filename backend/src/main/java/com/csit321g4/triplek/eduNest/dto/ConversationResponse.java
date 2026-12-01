package com.csit321g4.triplek.eduNest.dto;

import java.time.LocalDateTime;

public record ConversationResponse(
        Integer dormId,
        String dormName,
        Integer studentId,
        String studentName,
        String lastMessage,
        LocalDateTime lastMessageAt
) {
}
