package com.csit321g4.triplek.eduNest.controller;

import com.csit321g4.triplek.eduNest.dto.ai.AiRecommendationResponse;
import com.csit321g4.triplek.eduNest.dto.ai.ChatbotRequest;
import com.csit321g4.triplek.eduNest.dto.ai.ChatbotResponse;
import com.csit321g4.triplek.eduNest.dto.ai.ReviewAnalysisResponse;
import com.csit321g4.triplek.eduNest.security.Roles;
import com.csit321g4.triplek.eduNest.security.StudentPrincipal;
import com.csit321g4.triplek.eduNest.service.ai.AiRecommendationService;
import com.csit321g4.triplek.eduNest.service.ai.ClaudeClient;
import com.csit321g4.triplek.eduNest.service.ai.DormChatbotService;
import com.csit321g4.triplek.eduNest.service.ai.ReviewAnalysisService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/ai")
public class AiController {

    private final AiRecommendationService recommendations;
    private final ReviewAnalysisService reviewAnalysis;
    private final DormChatbotService chatbot;
    private final ClaudeClient claude;

    public AiController(
            AiRecommendationService recommendations,
            ReviewAnalysisService reviewAnalysis,
            DormChatbotService chatbot,
            ClaudeClient claude
    ) {
        this.recommendations = recommendations;
        this.reviewAnalysis = reviewAnalysis;
        this.chatbot = chatbot;
        this.claude = claude;
    }

    @GetMapping("/status")
    public Map<String, Boolean> status() {
        return Map.of("enabled", claude.isEnabled());
    }

    @GetMapping("/recommendations")
    @PreAuthorize("hasRole('STUDENT')")
    public AiRecommendationResponse recommendations(@AuthenticationPrincipal StudentPrincipal student) {
        return recommendations.recommend(student.getId());
    }

    @GetMapping("/reviews/{dormId}/analysis")
    @PreAuthorize("hasAnyRole('STUDENT', 'OWNER')")
    public ReviewAnalysisResponse reviewAnalysis(@PathVariable Integer dormId) {
        return reviewAnalysis.analyse(dormId);
    }

    @PostMapping("/chat")
    @PreAuthorize("hasAnyRole('STUDENT', 'OWNER')")
    public ChatbotResponse chat(@AuthenticationPrincipal StudentPrincipal user, @RequestBody ChatbotRequest request) {
        return chatbot.reply(user.getId(), Roles.of(user), request);
    }
}
