package com.csit321g4.triplek.eduNest.service.ai;

import com.csit321g4.triplek.eduNest.dto.DormDetailsResponse;
import com.csit321g4.triplek.eduNest.entity.Dorm;
import com.csit321g4.triplek.eduNest.entity.Review;
import com.csit321g4.triplek.eduNest.entity.StudentPreference;
import com.csit321g4.triplek.eduNest.repository.ReviewRepository;
import com.csit321g4.triplek.eduNest.service.DormDetailsService;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.OptionalDouble;
import java.util.stream.Collectors;

/** Turns dorms, reviews and preferences into compact plain-text fact sheets for Claude prompts. */
@Service
public class DormKnowledgeService {

    static final int MAX_COMMENTS_PER_DORM = 5;

    public record ReviewStats(int count, Double averageNoise, Double averageStudyFriendly, List<String> comments) {
        static final ReviewStats EMPTY = new ReviewStats(0, null, null, List.of());
    }

    private final DormDetailsService dormDetailsService;
    private final ReviewRepository reviewRepository;

    public DormKnowledgeService(DormDetailsService dormDetailsService, ReviewRepository reviewRepository) {
        this.dormDetailsService = dormDetailsService;
        this.reviewRepository = reviewRepository;
    }

    public Map<Integer, DormDetailsResponse> details(List<Dorm> dorms) {
        return dormDetailsService.toResponses(dorms);
    }

    public Map<Integer, ReviewStats> reviewStats(List<Integer> dormIds) {
        if (dormIds.isEmpty()) {
            return Map.of();
        }
        Map<Integer, List<Review>> byDorm = reviewRepository.findByDorm_DormIdIn(dormIds).stream()
                .filter(review -> review.getDorm() != null)
                .collect(Collectors.groupingBy(review -> review.getDorm().getDormId()));
        return byDorm.entrySet().stream().collect(Collectors.toMap(Map.Entry::getKey, entry -> stats(entry.getValue())));
    }

    public static ReviewStats stats(List<Review> reviews) {
        if (reviews.isEmpty()) {
            return ReviewStats.EMPTY;
        }
        List<String> comments = reviews.stream()
                .map(Review::getComment)
                .filter(comment -> comment != null && !comment.isBlank())
                .map(String::trim)
                .limit(MAX_COMMENTS_PER_DORM)
                .toList();
        return new ReviewStats(
                reviews.size(),
                average(reviews.stream().map(Review::getNoiseRating).toList()),
                average(reviews.stream().map(Review::getStudyFriendlyRating).toList()),
                comments
        );
    }

    public String factSheet(DormDetailsResponse dorm, ReviewStats stats) {
        ReviewStats reviews = stats == null ? ReviewStats.EMPTY : stats;
        StringBuilder sheet = new StringBuilder()
                .append("<dorm id=\"").append(dorm.dormId()).append("\">\n")
                .append("name: ").append(orUnknown(dorm.name())).append('\n')
                .append("address: ").append(orUnknown(dorm.address())).append('\n')
                .append("monthly base price: ").append(orUnknown(dorm.basePrice())).append('\n')
                .append("distance to campus (km): ").append(orUnknown(dorm.distanceToCampusKm())).append('\n')
                .append("overall noise level: ").append(orUnknown(dorm.overallNoiseLevel())).append('\n')
                .append("amenities and study spaces: ")
                .append(dorm.amenities() == null || dorm.amenities().isEmpty() ? "none listed" : String.join("; ", dorm.amenities()))
                .append('\n')
                .append("review count: ").append(reviews.count()).append('\n');
        if (reviews.count() > 0) {
            sheet.append("average noise rating (1-5): ").append(format(reviews.averageNoise())).append('\n')
                    .append("average study-friendly rating (1-5, higher is better): ")
                    .append(format(reviews.averageStudyFriendly())).append('\n');
            for (String comment : reviews.comments()) {
                sheet.append("review comment: \"").append(comment.replace('\n', ' ')).append("\"\n");
            }
        }
        return sheet.append("</dorm>").toString();
    }

    public String preferenceSheet(StudentPreference preference) {
        if (preference == null) {
            return "The student has not saved any preferences yet.";
        }
        List<String> lines = new ArrayList<>();
        if (preference.getStyle() != null && preference.getStyle().getStyleName() != null) {
            String description = preference.getStyle().getDescription();
            lines.add("learning style: " + preference.getStyle().getStyleName()
                    + (description == null || description.isBlank() ? "" : " (" + description.trim() + ")"));
        }
        if (preference.getPreferredNoiseLevel() != null) {
            lines.add("preferred noise level: " + preference.getPreferredNoiseLevel());
        }
        if (preference.getBudgetMax() != null) {
            lines.add("maximum monthly budget: " + preference.getBudgetMax());
        }
        if (preference.getMaxDistanceKm() != null) {
            lines.add("maximum distance to campus (km): " + preference.getMaxDistanceKm());
        }
        if (preference.getStudyStartHour() != null && preference.getStudyEndHour() != null) {
            lines.add("usual study hours: " + preference.getStudyStartHour() + ":00 to " + preference.getStudyEndHour() + ":00");
        }
        if (Boolean.TRUE.equals(preference.getNeedsSharedStudySpace())) {
            lines.add("needs a shared study space in the dorm");
        }
        return lines.isEmpty() ? "The student has not saved any preferences yet." : String.join("\n", lines);
    }

    private static Double average(List<Integer> ratings) {
        OptionalDouble average = ratings.stream().filter(rating -> rating != null).mapToInt(Integer::intValue).average();
        return average.isPresent() ? Math.round(average.getAsDouble() * 10) / 10.0 : null;
    }

    private static String format(Double value) {
        return value == null ? "unknown" : String.valueOf(value);
    }

    private static String orUnknown(Object value) {
        return value == null || value.toString().isBlank() ? "not listed" : value.toString();
    }
}
