package com.csit321g4.triplek.eduNest.controller;

import com.csit321g4.triplek.eduNest.dto.NotificationResponse;
import com.csit321g4.triplek.eduNest.security.StudentPrincipal;
import com.csit321g4.triplek.eduNest.service.NotificationService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/notifications")
@PreAuthorize("hasAnyRole('STUDENT', 'OWNER')")
public class NotificationController {

    private final NotificationService service;

    public NotificationController(NotificationService service) {
        this.service = service;
    }

    @GetMapping
    public List<NotificationResponse> list(@AuthenticationPrincipal StudentPrincipal user) {
        return service.list(user.getId());
    }

    @GetMapping("/unread-count")
    public Map<String, Long> unreadCount(@AuthenticationPrincipal StudentPrincipal user) {
        return Map.of("count", service.unreadCount(user.getId()));
    }

    @PutMapping("/{id}/read")
    public NotificationResponse markRead(@AuthenticationPrincipal StudentPrincipal user, @PathVariable Integer id) {
        return service.markRead(user.getId(), id);
    }

    @PutMapping("/read-all")
    public ResponseEntity<Void> markAllRead(@AuthenticationPrincipal StudentPrincipal user) {
        service.markAllRead(user.getId());
        return ResponseEntity.noContent().build();
    }
}
