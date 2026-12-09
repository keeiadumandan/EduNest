package com.csit321g4.triplek.eduNest.service.ai;

import com.csit321g4.triplek.eduNest.dto.DormDetailsResponse;
import com.csit321g4.triplek.eduNest.dto.RankedDormResponse;
import com.csit321g4.triplek.eduNest.dto.ai.AiRecommendationResponse;
import com.csit321g4.triplek.eduNest.dto.ai.ChatbotResponse;
import com.csit321g4.triplek.eduNest.entity.Dorm;
import com.csit321g4.triplek.eduNest.entity.Review;
import com.csit321g4.triplek.eduNest.entity.StudentPreference;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;

class AiFeaturesTest {

    private static DormDetailsResponse dorm(int id, String name, String price, String km, String noise) {
        return new DormDetailsResponse(id, name, "Addr " + id, new BigDecimal(price), new BigDecimal(km), noise, List.of());
    }

    private final List<RankedDormResponse> shortlist = List.of(
            new RankedDormResponse(dorm(1, "Alpha Hall", "4000", "1", "QUIET"), new BigDecimal("95.00")),
            new RankedDormResponse(dorm(2, "Beta House", "6000", "5", "LOUD"), new BigDecimal("60.00")));

    @Test
    void recommendationsIgnoreDormsClaudeInventedAndDuplicates() {
        AiRecommendationService service = new AiRecommendationService(null, null, null, null);
        var picks = new AiRecommendationService.AiPicks("Go quiet.", List.of(
                new AiRecommendationService.AiPick(2, "Lively", List.of("Social"), List.of()),
                new AiRecommendationService.AiPick(99, "Made up", List.of(), List.of()),
                new AiRecommendationService.AiPick(2, "Duplicate", List.of(), List.of())));

        AiRecommendationResponse response = service.fromAi(picks, shortlist);

        assertTrue(response.aiGenerated());
        assertEquals(1, response.recommendations().size());
        assertEquals(2, response.recommendations().get(0).dorm().dormId());
        assertEquals(new BigDecimal("60.00"), response.recommendations().get(0).matchScore());
    }

    @Test
    void fallbackRecommendationsExplainFitAgainstPreferences() {
        AiRecommendationService service = new AiRecommendationService(null, null, null, null);
        StudentPreference preference = new StudentPreference();
        preference.setBudgetMax(new BigDecimal("5000"));
        preference.setPreferredNoiseLevel("QUIET");

        AiRecommendationResponse response = service.fallback(shortlist, preference, Map.of());

        assertFalse(response.aiGenerated());
        assertEquals(1, response.recommendations().get(0).dorm().dormId());
        assertTrue(response.recommendations().get(0).highlights().contains("Within your budget"));
        assertTrue(response.recommendations().get(1).concerns().contains("Above your budget"));
    }

    @Test
    void reviewStatsAverageRatings() {
        Review first = new Review();
        first.setNoiseRating(4);
        first.setStudyFriendlyRating(5);
        first.setComment("Quiet and fast wifi");
        Review second = new Review();
        second.setNoiseRating(2);
        second.setStudyFriendlyRating(4);

        var stats = DormKnowledgeService.stats(List.of(first, second));

        assertEquals(2, stats.count());
        assertEquals(3.0, stats.averageNoise());
        assertEquals(4.5, stats.averageStudyFriendly());
        assertEquals(List.of("Quiet and fast wifi"), stats.comments());
    }

    @Test
    void reviewFallbackFindsProsAndSentiment() {
        ReviewAnalysisService service = new ReviewAnalysisService(null, null, mock(ClaudeClient.class));
        Review review = new Review();
        review.setNoiseRating(5);
        review.setStudyFriendlyRating(5);
        review.setComment("Very quiet, clean and the wifi is fast.");
        Dorm dorm = new Dorm();
        dorm.setDormId(1);
        dorm.setName("Alpha Hall");

        var analysis = service.fallback(dorm, List.of(review), DormKnowledgeService.stats(List.of(review)));

        assertEquals("POSITIVE", analysis.sentiment());
        assertTrue(analysis.pros().contains("Quiet environment"));
        assertFalse(analysis.aiGenerated());
    }

    @Test
    void chatbotFallbackAnswersCheapestQuestion() {
        DormChatbotService service = new DormChatbotService(null, null, null, null);
        List<DormDetailsResponse> catalog = shortlist.stream().map(RankedDormResponse::dorm).toList();

        ChatbotResponse response = service.fallback("What is the cheapest dorm?", catalog, Map.of(), null);

        assertFalse(response.aiGenerated());
        assertEquals(List.of(1, 2), response.mentionedDormIds());
        assertTrue(response.reply().startsWith("The most affordable dorms are:\n• Alpha Hall [dorm:1]"));
    }

    @Test
    void chatbotKeepsOnlyRealDormTags() {
        Map<Integer, DormDetailsResponse> details = Map.of(1, shortlist.get(0).dorm());
        assertEquals(List.of(1), DormChatbotService.mentionedDormIds("Try Alpha [dorm:1] or Fake [dorm:42] [dorm:1]", details));
    }
}
