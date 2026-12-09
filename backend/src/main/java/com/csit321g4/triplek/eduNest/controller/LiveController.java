package com.csit321g4.triplek.eduNest.controller;

import com.csit321g4.triplek.eduNest.entity.UserRole;
import com.csit321g4.triplek.eduNest.security.Roles;
import com.csit321g4.triplek.eduNest.security.StudentPrincipal;
import com.csit321g4.triplek.eduNest.service.LiveChatService;
import com.csit321g4.triplek.eduNest.service.LiveEventService;
import com.csit321g4.triplek.eduNest.service.MessageService;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.Map;

@RestController
@RequestMapping("/api/live")
@PreAuthorize("hasAnyRole('STUDENT', 'OWNER')")
public class LiveController {

    public record TypingRequest(Integer dormId, Integer studentId, String name) {
    }

    private final LiveEventService liveEvents;
    private final LiveChatService liveChat;
    private final MessageService messageService;

    public LiveController(LiveEventService liveEvents, LiveChatService liveChat, MessageService messageService) {
        this.liveEvents = liveEvents;
        this.liveChat = liveChat;
        this.messageService = messageService;
    }

    /** One long-lived stream per tab: events "message", "typing", "notification", "unread-count". */
    @GetMapping(path = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter stream(@AuthenticationPrincipal StudentPrincipal user) {
        return liveEvents.connect(user.getId());
    }

    @PostMapping("/typing")
    public ResponseEntity<Void> typing(@AuthenticationPrincipal StudentPrincipal user, @RequestBody TypingRequest request) {
        liveChat.typing(user.getId(), request.name(), Roles.of(user), request.dormId(), request.studentId());
        return ResponseEntity.accepted().build();
    }

    /** Whether the other person in a conversation currently has EduNest open. */
    @GetMapping("/presence")
    public Map<String, Boolean> presence(
            @AuthenticationPrincipal StudentPrincipal user,
            @RequestParam Integer dormId,
            @RequestParam(required = false) Integer studentId
    ) {
        UserRole role = Roles.of(user);
        Integer counterpart = messageService.resolveCounterpart(user.getId(), role, dormId, studentId);
        return Map.of("online", liveChat.isOnline(counterpart));
    }
}
