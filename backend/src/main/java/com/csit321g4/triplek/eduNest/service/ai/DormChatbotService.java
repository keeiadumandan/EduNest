package com.csit321g4.triplek.eduNest.service.ai;

import com.anthropic.models.beta.messages.BetaOutputConfig;
import com.csit321g4.triplek.eduNest.dto.DormDetailsResponse;
import com.csit321g4.triplek.eduNest.dto.ai.ChatbotRequest;
import com.csit321g4.triplek.eduNest.dto.ai.ChatbotResponse;
import com.csit321g4.triplek.eduNest.entity.Dorm;
import com.csit321g4.triplek.eduNest.entity.StudentPreference;
import com.csit321g4.triplek.eduNest.entity.UserRole;
import com.csit321g4.triplek.eduNest.repository.DormRepository;
import com.csit321g4.triplek.eduNest.repository.StudentPreferenceRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Dorm chatbot: answers questions about the listed dorms, grounded in the live database. */
@Service
public class DormChatbotService {

    static final int MAX_TURNS = 20;
    static final int MAX_MESSAGE_LENGTH = 2000;
    static final int MAX_DORMS_IN_CONTEXT = 60;

    private static final Pattern DORM_TAG = Pattern.compile("\\[dorm:(\\d+)]");

    private static final String SYSTEM_PROMPT = """
            You are Nestor, the friendly dorm assistant inside EduNest, a dorm-finding app for university students.
            You help students find and compare dorms that suit how they study, and you help dorm owners
            understand their listings.

            Answer only from the dorm catalog and student profile below. If the catalog does not contain the
            answer (for example, exact availability or a phone number), say so and suggest messaging the owner
            from the dorm's listing. Never invent dorms, prices, amenities or reviews.
            Reply in a short, conversational way: a few sentences or a short list. Each time you name a dorm
            from the catalog, write its tag right after the name, like "Sunrise Residences [dorm:12]".
            The app turns these tags into links. Politely steer unrelated questions back to dorms and studying.
            """;

    private final DormRepository dormRepository;
    private final StudentPreferenceRepository preferenceRepository;
    private final DormKnowledgeService knowledge;
    private final ClaudeClient claude;

    public DormChatbotService(
            DormRepository dormRepository,
            StudentPreferenceRepository preferenceRepository,
            DormKnowledgeService knowledge,
            ClaudeClient claude
    ) {
        this.dormRepository = dormRepository;
        this.preferenceRepository = preferenceRepository;
        this.knowledge = knowledge;
        this.claude = claude;
    }

    @Transactional(readOnly = true)
    public ChatbotResponse reply(Integer userId, UserRole role, ChatbotRequest request) {
        List<ClaudeClient.ChatTurn> turns = validate(request);
        List<Dorm> dorms = dormRepository.findAll().stream().limit(MAX_DORMS_IN_CONTEXT).toList();
        Map<Integer, DormDetailsResponse> details = knowledge.details(dorms);
        Map<Integer, DormKnowledgeService.ReviewStats> reviews =
                knowledge.reviewStats(dorms.stream().map(Dorm::getDormId).toList());
        StudentPreference preference = role == UserRole.STUDENT
                ? preferenceRepository.findByStudent_StudentIdOrderByUpdatedAtDesc(userId).stream().findFirst().orElse(null)
                : null;

        StringBuilder system = new StringBuilder(SYSTEM_PROMPT)
                .append("\n<user>\nrole: ").append(role).append('\n')
                .append(role == UserRole.STUDENT ? knowledge.preferenceSheet(preference) : "")
                .append("\n</user>\n\n<dorm_catalog>\n");
        for (Dorm dorm : dorms) {
            DormDetailsResponse detail = details.get(dorm.getDormId());
            if (detail != null) {
                system.append(knowledge.factSheet(detail, reviews.get(dorm.getDormId()))).append('\n');
            }
        }
        system.append("</dorm_catalog>");

        List<DormDetailsResponse> catalog = new ArrayList<>(details.values());
        return claude.chat(system.toString(), turns, BetaOutputConfig.Effort.LOW)
                .map(reply -> new ChatbotResponse(reply, mentionedDormIds(reply, details), true))
                .orElseGet(() -> fallback(turns.get(turns.size() - 1).content(), catalog, reviews, preference));
    }

    private List<ClaudeClient.ChatTurn> validate(ChatbotRequest request) {
        if (request == null || request.messages() == null || request.messages().isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Send at least one message");
        }
        List<ChatbotRequest.ChatbotMessage> recent = request.messages().subList(
                Math.max(0, request.messages().size() - MAX_TURNS), request.messages().size());
        List<ClaudeClient.ChatTurn> turns = new ArrayList<>();
        for (ChatbotRequest.ChatbotMessage message : recent) {
            if (message == null || message.content() == null || message.content().isBlank()) {
                continue;
            }
            String role = "assistant".equals(message.role()) ? "assistant" : "user";
            String content = message.content().trim();
            if (content.length() > MAX_MESSAGE_LENGTH) {
                content = content.substring(0, MAX_MESSAGE_LENGTH);
            }
            // The API expects user/assistant turns to alternate; merge consecutive turns from the same side.
            if (!turns.isEmpty() && turns.get(turns.size() - 1).role().equals(role)) {
                ClaudeClient.ChatTurn previous = turns.remove(turns.size() - 1);
                content = previous.content() + "\n\n" + content;
            }
            turns.add(new ClaudeClient.ChatTurn(role, content));
        }
        while (!turns.isEmpty() && !"user".equals(turns.get(0).role())) {
            turns.remove(0);
        }
        if (turns.isEmpty() || !"user".equals(turns.get(turns.size() - 1).role())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The last message must be from the user");
        }
        return turns;
    }

    static List<Integer> mentionedDormIds(String reply, Map<Integer, DormDetailsResponse> details) {
        List<Integer> ids = new ArrayList<>();
        Matcher matcher = DORM_TAG.matcher(reply);
        while (matcher.find()) {
            Integer id = Integer.valueOf(matcher.group(1));
            if (details.containsKey(id) && !ids.contains(id)) {
                ids.add(id);
            }
        }
        return ids;
    }

    /** Keyword-based answers used when Claude is not configured or unreachable. */
    ChatbotResponse fallback(
            String question,
            List<DormDetailsResponse> catalog,
            Map<Integer, DormKnowledgeService.ReviewStats> reviews,
            StudentPreference preference
    ) {
        String q = question.toLowerCase(Locale.ROOT);
        if (catalog.isEmpty()) {
            return new ChatbotResponse("There are no dorms listed yet. Check back soon!", List.of(), false);
        }

        for (DormDetailsResponse dorm : catalog) {
            if (dorm.name() != null && q.contains(dorm.name().toLowerCase(Locale.ROOT))) {
                DormKnowledgeService.ReviewStats stats = reviews.get(dorm.dormId());
                String reply = dorm.name() + " [dorm:" + dorm.dormId() + "] costs " + orNotListed(dorm.basePrice())
                        + " a month, is " + orNotListed(dorm.distanceToCampusKm()) + " km from campus and is "
                        + (dorm.overallNoiseLevel() == null ? "of unknown noise level" : dorm.overallNoiseLevel().toLowerCase(Locale.ROOT))
                        + ". Amenities: " + (dorm.amenities().isEmpty() ? "none listed" : String.join(", ", dorm.amenities())) + "."
                        + (stats == null ? " It has no reviews yet."
                        : " " + stats.count() + " review(s), study-friendly " + stats.averageStudyFriendly() + "/5.");
                return new ChatbotResponse(reply, List.of(dorm.dormId()), false);
            }
        }

        if (containsAny(q, "cheap", "budget", "afford", "price", "cost")) {
            return list("The most affordable dorms are:", catalog, Comparator.comparing(
                    DormDetailsResponse::basePrice, Comparator.nullsLast(Comparator.naturalOrder())),
                    dorm -> orNotListed(dorm.basePrice()) + " a month");
        }
        if (containsAny(q, "near", "close", "distance", "walk", "far")) {
            return list("The dorms closest to campus are:", catalog, Comparator.comparing(
                    DormDetailsResponse::distanceToCampusKm, Comparator.nullsLast(Comparator.naturalOrder())),
                    dorm -> orNotListed(dorm.distanceToCampusKm()) + " km away");
        }
        if (containsAny(q, "quiet", "noise", "silent", "peaceful")) {
            List<String> order = List.of("SILENT", "QUIET", "MODERATE", "LOUD");
            return list("The quietest dorms are:", catalog, Comparator.comparingInt(dorm -> {
                int index = dorm.overallNoiseLevel() == null ? -1 : order.indexOf(dorm.overallNoiseLevel().trim().toUpperCase(Locale.ROOT));
                return index < 0 ? order.size() : index;
            }), dorm -> dorm.overallNoiseLevel() == null ? "noise not listed" : dorm.overallNoiseLevel().toLowerCase(Locale.ROOT));
        }
        if (containsAny(q, "study", "studying", "focus", "library")) {
            return list("Dorms students rate best for studying:", catalog, Comparator.comparing(
                    (DormDetailsResponse dorm) -> reviews.get(dorm.dormId()) == null ? null : reviews.get(dorm.dormId()).averageStudyFriendly(),
                    Comparator.nullsLast(Comparator.reverseOrder())),
                    dorm -> reviews.get(dorm.dormId()) == null || reviews.get(dorm.dormId()).averageStudyFriendly() == null
                            ? "no ratings yet" : "study-friendly " + reviews.get(dorm.dormId()).averageStudyFriendly() + "/5");
        }
        if (preference != null && containsAny(q, "recommend", "best", "suggest", "match", "for me")) {
            return new ChatbotResponse("Open the AI Picks tab for recommendations based on your saved preferences.", List.of(), false);
        }
        return new ChatbotResponse("""
                I can help you find a dorm. Try asking:
                • "What are the cheapest dorms?"
                • "Which dorms are closest to campus?"
                • "Which dorms are quiet?"
                • "Which dorm is best for studying?"
                • or ask about a dorm by name.""", List.of(), false);
    }

    private ChatbotResponse list(
            String heading,
            List<DormDetailsResponse> catalog,
            Comparator<DormDetailsResponse> order,
            Function<DormDetailsResponse, String> detail
    ) {
        List<DormDetailsResponse> top = catalog.stream().sorted(order).limit(3).toList();
        StringBuilder reply = new StringBuilder(heading);
        for (DormDetailsResponse dorm : top) {
            reply.append("\n• ").append(dorm.name()).append(" [dorm:").append(dorm.dormId()).append("] — ").append(detail.apply(dorm));
        }
        return new ChatbotResponse(reply.toString(), top.stream().map(DormDetailsResponse::dormId).toList(), false);
    }

    private static boolean containsAny(String text, String... words) {
        for (String word : words) {
            if (text.contains(word)) return true;
        }
        return false;
    }

    private static String orNotListed(BigDecimal value) {
        return value == null ? "(not listed)" : value.stripTrailingZeros().toPlainString();
    }
}
