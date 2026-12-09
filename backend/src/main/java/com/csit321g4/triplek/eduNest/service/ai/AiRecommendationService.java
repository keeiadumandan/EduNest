package com.csit321g4.triplek.eduNest.service.ai;

import com.anthropic.models.beta.messages.BetaOutputConfig;
import com.csit321g4.triplek.eduNest.dto.DormDetailsResponse;
import com.csit321g4.triplek.eduNest.dto.RankedDormResponse;
import com.csit321g4.triplek.eduNest.dto.ai.AiRecommendation;
import com.csit321g4.triplek.eduNest.dto.ai.AiRecommendationResponse;
import com.csit321g4.triplek.eduNest.entity.StudentPreference;
import com.csit321g4.triplek.eduNest.repository.StudentPreferenceRepository;
import com.csit321g4.triplek.eduNest.service.MatchService;
import com.fasterxml.jackson.annotation.JsonPropertyDescription;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * AI recommendation engine: takes the rule-based ranked match list as a shortlist, then asks Claude to
 * re-rank it using the things the formula cannot read (learning style, study hours, review comments)
 * and to explain each pick in plain language.
 */
@Service
public class AiRecommendationService {

    static final int SHORTLIST_SIZE = 8;
    static final int RESULT_SIZE = 5;

    private static final String SYSTEM_PROMPT = """
            You are the recommendation engine for EduNest, a dorm-finding app for university students.
            You receive one student's study profile and a shortlist of dorms that a formula has already scored
            on budget, distance, noise and study-space fit. Your job is to pick the dorms that will best support
            this student's studying and explain why, in a friendly, specific way the student can act on.

            Weigh the formula's score, but also use what it cannot see: the student's learning style and study
            hours, the amenities, and what reviewers actually say. Base every claim on the facts given; if
            something is not listed, say it is unknown rather than guessing. Address the student as "you".
            Keep each reason to two sentences, and each highlight or concern to a short phrase.
            """;

    public record AiPick(
            @JsonPropertyDescription("The id attribute of a dorm from the shortlist") Integer dormId,
            @JsonPropertyDescription("Two sentences on why this dorm suits this student") String reason,
            @JsonPropertyDescription("Up to three short strengths for this student") List<String> highlights,
            @JsonPropertyDescription("Up to two short drawbacks or unknowns; empty if none") List<String> concerns
    ) {
    }

    public record AiPicks(
            @JsonPropertyDescription("One sentence summarising the overall advice") String summary,
            @JsonPropertyDescription("Best first, at most five dorms, each from the shortlist") List<AiPick> picks
    ) {
    }

    private final MatchService matchService;
    private final StudentPreferenceRepository preferenceRepository;
    private final DormKnowledgeService knowledge;
    private final ClaudeClient claude;

    public AiRecommendationService(
            MatchService matchService,
            StudentPreferenceRepository preferenceRepository,
            DormKnowledgeService knowledge,
            ClaudeClient claude
    ) {
        this.matchService = matchService;
        this.preferenceRepository = preferenceRepository;
        this.knowledge = knowledge;
        this.claude = claude;
    }

    @Transactional(readOnly = true)
    public AiRecommendationResponse recommend(Integer studentId) {
        List<RankedDormResponse> shortlist = matchService.getRankedDorms(studentId).stream()
                .limit(SHORTLIST_SIZE)
                .toList();
        if (shortlist.isEmpty()) {
            return new AiRecommendationResponse("No dorms are listed yet.", List.of(), false);
        }
        StudentPreference preference = preferenceRepository.findByStudent_StudentIdOrderByUpdatedAtDesc(studentId)
                .stream().findFirst().orElse(null);
        Map<Integer, DormKnowledgeService.ReviewStats> reviews = knowledge.reviewStats(
                shortlist.stream().map(match -> match.dorm().dormId()).toList());

        String prompt = buildPrompt(preference, shortlist, reviews);
        return claude.structured(SYSTEM_PROMPT, prompt, AiPicks.class, BetaOutputConfig.Effort.MEDIUM)
                .map(picks -> fromAi(picks, shortlist))
                .filter(response -> !response.recommendations().isEmpty())
                .orElseGet(() -> fallback(shortlist, preference, reviews));
    }

    private String buildPrompt(
            StudentPreference preference,
            List<RankedDormResponse> shortlist,
            Map<Integer, DormKnowledgeService.ReviewStats> reviews
    ) {
        StringBuilder prompt = new StringBuilder("<student_profile>\n")
                .append(knowledge.preferenceSheet(preference))
                .append("\n</student_profile>\n\n<shortlist>\n");
        for (RankedDormResponse match : shortlist) {
            prompt.append("formula match score: ").append(match.matchScore()).append("%\n")
                    .append(knowledge.factSheet(match.dorm(), reviews.get(match.dorm().dormId())))
                    .append("\n\n");
        }
        return prompt.append("</shortlist>\n\nRecommend up to ").append(RESULT_SIZE)
                .append(" dorms from the shortlist for this student, best first.").toString();
    }

    AiRecommendationResponse fromAi(AiPicks picks, List<RankedDormResponse> shortlist) {
        Map<Integer, RankedDormResponse> byId = shortlist.stream()
                .collect(Collectors.toMap(match -> match.dorm().dormId(), match -> match, (a, b) -> a, LinkedHashMap::new));
        Set<Integer> used = new LinkedHashSet<>();
        List<AiRecommendation> recommendations = new ArrayList<>();
        for (AiPick pick : picks.picks() == null ? List.<AiPick>of() : picks.picks()) {
            RankedDormResponse match = pick.dormId() == null ? null : byId.get(pick.dormId());
            // Ignore ids that are not on the shortlist and duplicates, so Claude can never invent a dorm.
            if (match == null || !used.add(pick.dormId()) || recommendations.size() >= RESULT_SIZE) {
                continue;
            }
            recommendations.add(new AiRecommendation(
                    match.dorm(),
                    match.matchScore(),
                    pick.reason(),
                    limit(pick.highlights(), 3),
                    limit(pick.concerns(), 2)
            ));
        }
        return new AiRecommendationResponse(picks.summary(), recommendations, true);
    }

    AiRecommendationResponse fallback(
            List<RankedDormResponse> shortlist,
            StudentPreference preference,
            Map<Integer, DormKnowledgeService.ReviewStats> reviews
    ) {
        List<AiRecommendation> recommendations = shortlist.stream()
                .limit(RESULT_SIZE)
                .map(match -> explain(match, preference, reviews.get(match.dorm().dormId())))
                .toList();
        return new AiRecommendationResponse(
                "Ranked by how well each dorm fits your budget, distance, noise and study-space preferences.",
                recommendations,
                false
        );
    }

    private AiRecommendation explain(
            RankedDormResponse match,
            StudentPreference preference,
            DormKnowledgeService.ReviewStats stats
    ) {
        DormDetailsResponse dorm = match.dorm();
        List<String> highlights = new ArrayList<>();
        List<String> concerns = new ArrayList<>();
        if (preference != null) {
            compare(preference.getBudgetMax(), dorm.basePrice(), "Within your budget", "Above your budget", highlights, concerns);
            compare(preference.getMaxDistanceKm(), dorm.distanceToCampusKm(), "Close enough to campus", "Farther than you wanted", highlights, concerns);
            if (preference.getPreferredNoiseLevel() != null && dorm.overallNoiseLevel() != null) {
                if (preference.getPreferredNoiseLevel().trim().equalsIgnoreCase(dorm.overallNoiseLevel().trim())) {
                    highlights.add("Matches your " + dorm.overallNoiseLevel().toLowerCase(Locale.ROOT) + " noise preference");
                } else {
                    concerns.add("Noise level is " + dorm.overallNoiseLevel().toLowerCase(Locale.ROOT));
                }
            }
        }
        if (stats != null && stats.averageStudyFriendly() != null && stats.averageStudyFriendly() >= 4) {
            highlights.add("Reviewers rate it study-friendly (" + stats.averageStudyFriendly() + "/5)");
        }
        if (stats == null || stats.count() == 0) {
            concerns.add("No student reviews yet");
        }
        String reason = "This dorm scores " + match.matchScore() + "% against your saved preferences"
                + (highlights.isEmpty() ? "." : ": " + String.join(", ", highlights).toLowerCase(Locale.ROOT) + ".");
        return new AiRecommendation(dorm, match.matchScore(), reason, limit(highlights, 3), limit(concerns, 2));
    }

    private void compare(BigDecimal max, BigDecimal actual, String good, String bad, List<String> highlights, List<String> concerns) {
        if (max == null || actual == null) {
            return;
        }
        (actual.compareTo(max) <= 0 ? highlights : concerns).add(actual.compareTo(max) <= 0 ? good : bad);
    }

    private static List<String> limit(List<String> items, int max) {
        return items == null ? List.of() : items.stream().filter(item -> item != null && !item.isBlank()).limit(max).toList();
    }
}
