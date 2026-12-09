package com.csit321g4.triplek.eduNest.service.ai;

import com.anthropic.client.AnthropicClient;
import com.anthropic.client.okhttp.AnthropicOkHttpClient;
import com.anthropic.errors.AnthropicException;
import com.anthropic.models.beta.AnthropicBeta;
import com.anthropic.models.beta.messages.BetaMessage;
import com.anthropic.models.beta.messages.BetaOutputConfig;
import com.anthropic.models.beta.messages.BetaStopReason;
import com.anthropic.models.beta.messages.MessageCreateParams;
import com.anthropic.models.beta.messages.StructuredMessage;
import com.anthropic.models.beta.messages.StructuredMessageCreateParams;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

/**
 * Thin wrapper around the Anthropic Java SDK used by every AI feature.
 *
 * Every method returns Optional.empty() when the AI is switched off, no credentials are configured,
 * the request fails, or Claude declines. Callers then use their rule-based fallback, so the app keeps
 * working offline (for example during a demo without internet).
 */
@Component
public class ClaudeClient {

    private static final Logger log = LoggerFactory.getLogger(ClaudeClient.class);

    public record ChatTurn(String role, String content) {
    }

    private final boolean enabled;
    private final String model;
    private volatile AnthropicClient client;
    private volatile boolean clientUnavailable;

    public ClaudeClient(
            @Value("${app.ai.enabled:true}") boolean enabled,
            @Value("${app.ai.model:claude-opus-5-5}") String model
    ) {
        this.enabled = enabled;
        this.model = model;
    }

    public boolean isEnabled() {
        return enabled && client() != null;
    }

    /** Asks Claude for a JSON answer that matches {@code type} (a record) and returns it parsed. */
    public <T> Optional<T> structured(String system, String prompt, Class<T> type, BetaOutputConfig.Effort effort) {
        AnthropicClient anthropic = enabled ? client() : null;
        if (anthropic == null) {
            return Optional.empty();
        }
        try {
            StructuredMessageCreateParams<T> params = MessageCreateParams.builder()
                    .model(model)
                    .maxTokens(16000L)
                    .system(system)
                    .addUserMessage(prompt)
                    .outputConfig(type, effort)
                    .addBeta(AnthropicBeta.SERVER_SIDE_FALLBACK_2026_07_01)
                    .fallbacksDefault()
                    .build();
            StructuredMessage<T> response = anthropic.beta().messages().create(params);
            if (isRefusalOrTruncated(response.stopReason())) {
                return Optional.empty();
            }
            return response.content().stream()
                    .flatMap(block -> block.text().stream())
                    .map(text -> text.text())
                    .findFirst();
        } catch (AnthropicException | IllegalStateException exception) {
            log.warn("Claude structured request failed, using fallback: {}", exception.getMessage());
            return Optional.empty();
        }
    }

    /** Sends a multi-turn conversation and returns Claude's text reply. */
    public Optional<String> chat(String system, List<ChatTurn> turns, BetaOutputConfig.Effort effort) {
        AnthropicClient anthropic = enabled ? client() : null;
        if (anthropic == null || turns.isEmpty()) {
            return Optional.empty();
        }
        try {
            MessageCreateParams.Builder builder = MessageCreateParams.builder()
                    .model(model)
                    .maxTokens(16000L)
                    .system(system)
                    .outputConfig(BetaOutputConfig.builder().effort(effort).build())
                    .addBeta(AnthropicBeta.SERVER_SIDE_FALLBACK_2026_07_01)
                    .fallbacksDefault();
            for (ChatTurn turn : turns) {
                if ("assistant".equals(turn.role())) {
                    builder.addAssistantMessage(turn.content());
                } else {
                    builder.addUserMessage(turn.content());
                }
            }
            BetaMessage response = anthropic.beta().messages().create(builder.build());
            if (isRefusalOrTruncated(response.stopReason())) {
                return Optional.empty();
            }
            String text = response.content().stream()
                    .flatMap(block -> block.text().stream())
                    .map(textBlock -> textBlock.text())
                    .reduce("", (first, second) -> first + second)
                    .trim();
            return text.isEmpty() ? Optional.empty() : Optional.of(text);
        } catch (AnthropicException | IllegalStateException exception) {
            log.warn("Claude chat request failed, using fallback: {}", exception.getMessage());
            return Optional.empty();
        }
    }

    private boolean isRefusalOrTruncated(Optional<BetaStopReason> stopReason) {
        return stopReason
                .map(reason -> reason.equals(BetaStopReason.REFUSAL) || reason.equals(BetaStopReason.MAX_TOKENS))
                .orElse(false);
    }

    private AnthropicClient client() {
        if (client != null || clientUnavailable) {
            return client;
        }
        synchronized (this) {
            if (client == null && !clientUnavailable) {
                try {
                    // Reads ANTHROPIC_API_KEY, or the profile stored by `ant auth login`.
                    client = AnthropicOkHttpClient.fromEnv();
                } catch (RuntimeException exception) {
                    clientUnavailable = true;
                    log.info("No Anthropic credentials found; AI features use their offline fallback.");
                }
            }
        }
        return client;
    }
}
