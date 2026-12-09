package com.csit321g4.triplek.eduNest.service.ai;

import com.anthropic.models.beta.messages.BetaOutputConfig;
import com.csit321g4.triplek.eduNest.dto.ai.ReviewAnalysisResponse;
import com.csit321g4.triplek.eduNest.entity.Dorm;
import com.csit321g4.triplek.eduNest.entity.Review;
import com.csit321g4.triplek.eduNest.repository.DormRepository;
import com.csit321g4.triplek.eduNest.repository.ReviewRepository;
import com.fasterxml.jackson.annotation.JsonPropertyDescription;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/** AI review analysis: summarises all reviews of one dorm into sentiment, pros, cons and recurring themes. */
@Service
public class ReviewAnalysisService {

    static final int MAX_REVIEWS_IN_PROMPT = 100;

    private static final String SYSTEM_PROMPT = """
            You analyse student reviews of a dorm for EduNest, a dorm-finding app for university students.
            Prospective residents read your analysis to decide whether the dorm suits studying.
            Summarise what reviewers agree on, especially noise, study spaces, internet speed, safety, cleanliness
            and value for money. Only report what the reviews support; mention when reviewers disagree.
            Write for students, in plain words. Keep the summary to at most three sentences and each pro, con
            or theme to a short phrase.
            """;

    public record AiReviewInsight(
            @JsonPropertyDescription("Exactly one of POSITIVE, MIXED or NEGATIVE") String sentiment,
            @JsonPropertyDescription("At most three sentences summarising the reviews") String summary,
            @JsonPropertyDescription("Up to four things reviewers like") List<String> pros,
            @JsonPropertyDescription("Up to four things reviewers dislike") List<String> cons,
            @JsonPropertyDescription("Up to five recurring topics, e.g. 'internet speed', 'quiet hours'") List<String> themes
    ) {
    }

    private static final Set<String> SENTIMENTS = Set.of("POSITIVE", "MIXED", "NEGATIVE");

    private static final Map<String, String> POSITIVE_WORDS = keywords(
            "quiet", "Quiet environment", "clean", "Clean", "fast", "Fast internet", "wifi", "Good Wi-Fi",
            "safe", "Feels safe", "friendly", "Friendly people", "spacious", "Spacious rooms",
            "affordable", "Affordable", "study", "Good for studying", "near", "Close to campus");
    private static final Map<String, String> NEGATIVE_WORDS = keywords(
            "noisy", "Noisy", "loud", "Loud at times", "dirty", "Cleanliness issues", "slow", "Slow internet",
            "expensive", "Expensive", "unsafe", "Safety concerns", "cramped", "Cramped rooms",
            "far", "Far from campus", "rude", "Unfriendly staff", "broken", "Maintenance issues");

    private final ReviewRepository reviewRepository;
    private final DormRepository dormRepository;
    private final ClaudeClient claude;

    public ReviewAnalysisService(ReviewRepository reviewRepository, DormRepository dormRepository, ClaudeClient claude) {
        this.reviewRepository = reviewRepository;
        this.dormRepository = dormRepository;
        this.claude = claude;
    }

    @Transactional(readOnly = true)
    public ReviewAnalysisResponse analyse(Integer dormId) {
        Dorm dorm = dormRepository.findById(dormId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Dorm not found"));
        List<Review> reviews = reviewRepository.findByDorm_DormIdOrderByCreatedAtDesc(dormId);
        DormKnowledgeService.ReviewStats stats = DormKnowledgeService.stats(reviews);

        if (reviews.isEmpty()) {
            return new ReviewAnalysisResponse(dormId, dorm.getName(), 0, null, null, "NONE",
                    "No reviews yet. Be the first to review this dorm.", List.of(), List.of(), List.of(), false);
        }

        return claude.structured(SYSTEM_PROMPT, buildPrompt(dorm, reviews, stats), AiReviewInsight.class,
                        BetaOutputConfig.Effort.MEDIUM)
                .map(insight -> new ReviewAnalysisResponse(
                        dormId,
                        dorm.getName(),
                        reviews.size(),
                        stats.averageNoise(),
                        stats.averageStudyFriendly(),
                        normaliseSentiment(insight.sentiment()),
                        insight.summary(),
                        limit(insight.pros(), 4),
                        limit(insight.cons(), 4),
                        limit(insight.themes(), 5),
                        true))
                .orElseGet(() -> fallback(dorm, reviews, stats));
    }

    private String buildPrompt(Dorm dorm, List<Review> reviews, DormKnowledgeService.ReviewStats stats) {
        StringBuilder prompt = new StringBuilder()
                .append("Dorm: ").append(dorm.getName()).append('\n')
                .append("Listed noise level: ").append(dorm.getOverallNoiseLevel() == null ? "not listed" : dorm.getOverallNoiseLevel()).append('\n')
                .append("Number of reviews: ").append(reviews.size()).append('\n')
                .append("Average noise rating (1-5): ").append(stats.averageNoise()).append('\n')
                .append("Average study-friendly rating (1-5, higher is better): ").append(stats.averageStudyFriendly())
                .append("\n\n<reviews>\n");
        reviews.stream().limit(MAX_REVIEWS_IN_PROMPT).forEach(review -> prompt
                .append("<review noise_rating=\"").append(review.getNoiseRating())
                .append("\" study_friendly_rating=\"").append(review.getStudyFriendlyRating()).append("\">")
                .append(review.getComment() == null || review.getComment().isBlank() ? "(no comment)" : review.getComment().trim())
                .append("</review>\n"));
        if (reviews.size() > MAX_REVIEWS_IN_PROMPT) {
            prompt.append("(Only the ").append(MAX_REVIEWS_IN_PROMPT).append(" most recent reviews are shown.)\n");
        }
        return prompt.append("</reviews>\n\nAnalyse these reviews.").toString();
    }

    ReviewAnalysisResponse fallback(Dorm dorm, List<Review> reviews, DormKnowledgeService.ReviewStats stats) {
        Map<String, Integer> pros = new LinkedHashMap<>();
        Map<String, Integer> cons = new LinkedHashMap<>();
        for (Review review : reviews) {
            String text = review.getComment() == null ? "" : review.getComment().toLowerCase(Locale.ROOT);
            POSITIVE_WORDS.forEach((word, label) -> {
                if (text.contains(word) && !text.contains("not " + word)) pros.merge(label, 1, Integer::sum);
            });
            NEGATIVE_WORDS.forEach((word, label) -> {
                if (text.contains(word)) cons.merge(label, 1, Integer::sum);
            });
        }
        double study = stats.averageStudyFriendly() == null ? 3 : stats.averageStudyFriendly();
        int balance = pros.values().stream().mapToInt(Integer::intValue).sum()
                - cons.values().stream().mapToInt(Integer::intValue).sum();
        String sentiment = study >= 4 && balance >= 0 ? "POSITIVE" : study <= 2 && balance <= 0 ? "NEGATIVE" : "MIXED";

        List<String> themes = new ArrayList<>();
        themes.addAll(pros.keySet());
        themes.addAll(cons.keySet());
        String summary = reviews.size() + (reviews.size() == 1 ? " student rated" : " students rated")
                + " this dorm " + stats.averageStudyFriendly() + "/5 for studying"
                + (stats.averageNoise() == null ? "." : " and " + stats.averageNoise() + "/5 for noise.");
        return new ReviewAnalysisResponse(dorm.getDormId(), dorm.getName(), reviews.size(), stats.averageNoise(),
                stats.averageStudyFriendly(), sentiment, summary, top(pros, 4), top(cons, 4), limit(themes, 5), false);
    }

    private static String normaliseSentiment(String sentiment) {
        String value = sentiment == null ? "" : sentiment.trim().toUpperCase(Locale.ROOT);
        return SENTIMENTS.contains(value) ? value : "MIXED";
    }

    private static List<String> top(Map<String, Integer> counts, int max) {
        return counts.entrySet().stream()
                .sorted(Map.Entry.<String, Integer>comparingByValue().reversed())
                .map(Map.Entry::getKey)
                .limit(max)
                .toList();
    }

    private static List<String> limit(List<String> items, int max) {
        return items == null ? List.of() : items.stream().filter(item -> item != null && !item.isBlank()).limit(max).toList();
    }

    private static Map<String, String> keywords(String... pairs) {
        Map<String, String> map = new LinkedHashMap<>();
        for (int i = 0; i < pairs.length; i += 2) {
            map.put(pairs[i], pairs[i + 1]);
        }
        return map;
    }
}
