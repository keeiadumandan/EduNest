package com.csit321g4.triplek.eduNest.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArraySet;

/**
 * Pushes real-time events (new chat messages, typing indicators, notifications) to logged-in users over
 * Server-Sent Events. Each browser tab holds one open stream; a user may have several tabs open.
 *
 * Connections are kept in memory, so this works for a single backend instance. To run several instances,
 * replace the map with a message broker (for example Redis pub/sub).
 */
@Service
public class LiveEventService {

    private static final Logger log = LoggerFactory.getLogger(LiveEventService.class);
    private static final long STREAM_TIMEOUT_MS = 30 * 60 * 1000L;

    private final Map<Integer, Set<SseEmitter>> emitters = new ConcurrentHashMap<>();

    public SseEmitter connect(Integer userId) {
        SseEmitter emitter = new SseEmitter(STREAM_TIMEOUT_MS);
        emitters.computeIfAbsent(userId, id -> new CopyOnWriteArraySet<>()).add(emitter);
        Runnable remove = () -> remove(userId, emitter);
        emitter.onCompletion(remove);
        emitter.onTimeout(remove);
        emitter.onError(error -> remove.run());
        send(userId, emitter, "connected", Map.of("userId", userId));
        return emitter;
    }

    public void publish(Integer userId, String eventName, Object payload) {
        Set<SseEmitter> userEmitters = emitters.get(userId);
        if (userEmitters == null) {
            return;
        }
        for (SseEmitter emitter : userEmitters) {
            send(userId, emitter, eventName, payload);
        }
    }

    public boolean isOnline(Integer userId) {
        Set<SseEmitter> userEmitters = emitters.get(userId);
        return userEmitters != null && !userEmitters.isEmpty();
    }

    /** Comment line every 25 s so proxies keep the stream open and dead connections are noticed. */
    @Scheduled(fixedRate = 25_000)
    public void heartbeat() {
        emitters.forEach((userId, userEmitters) -> {
            for (SseEmitter emitter : List.copyOf(userEmitters)) {
                try {
                    emitter.send(SseEmitter.event().comment("ping"));
                } catch (IOException | IllegalStateException exception) {
                    remove(userId, emitter);
                }
            }
        });
    }

    private void send(Integer userId, SseEmitter emitter, String eventName, Object payload) {
        try {
            emitter.send(SseEmitter.event().name(eventName).data(payload, MediaType.APPLICATION_JSON));
        } catch (IOException | IllegalStateException exception) {
            log.debug("Dropping closed live stream for user {}", userId);
            remove(userId, emitter);
        }
    }

    private void remove(Integer userId, SseEmitter emitter) {
        emitters.computeIfPresent(userId, (id, userEmitters) -> {
            userEmitters.remove(emitter);
            return userEmitters.isEmpty() ? null : userEmitters;
        });
    }
}
