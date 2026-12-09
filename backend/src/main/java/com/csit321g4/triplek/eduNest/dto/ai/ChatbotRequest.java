package com.csit321g4.triplek.eduNest.dto.ai;

import java.util.List;

/** The whole conversation so far; the last entry must be the user's new question. */
public record ChatbotRequest(List<ChatbotMessage> messages) {

    public record ChatbotMessage(String role, String content) {
    }
}
