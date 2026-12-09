package com.csit321g4.triplek.eduNest.dto.ai;

import java.util.List;

public record ChatbotResponse(String reply, List<Integer> mentionedDormIds, boolean aiGenerated) {
}
