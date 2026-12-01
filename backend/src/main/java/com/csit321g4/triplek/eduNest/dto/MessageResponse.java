package com.csit321g4.triplek.eduNest.dto;

import java.time.LocalDateTime;

public record MessageResponse(
        Integer messageId,
        Integer senderId,
        String senderName,
        Integer receiverId,
        String receiverName,
        Integer dormId,
        String content,
        LocalDateTime timestamp
) {
}
