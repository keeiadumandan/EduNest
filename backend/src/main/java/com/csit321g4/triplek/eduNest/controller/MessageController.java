package com.csit321g4.triplek.eduNest.controller;

import com.csit321g4.triplek.eduNest.dto.ConversationResponse;
import com.csit321g4.triplek.eduNest.dto.MessageRequest;
import com.csit321g4.triplek.eduNest.dto.MessageResponse;
import com.csit321g4.triplek.eduNest.entity.UserRole;
import com.csit321g4.triplek.eduNest.security.StudentPrincipal;
import com.csit321g4.triplek.eduNest.service.MessageService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/messages")
public class MessageController {

    private final MessageService messageService;

    public MessageController(MessageService messageService) {
        this.messageService = messageService;
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('STUDENT', 'OWNER')")
    public MessageResponse send(
            @AuthenticationPrincipal StudentPrincipal user,
            @RequestBody MessageRequest request
    ) {
        return messageService.send(user.getId(), roleOf(user), request);
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('STUDENT', 'OWNER')")
    public List<MessageResponse> history(
            @AuthenticationPrincipal StudentPrincipal user,
            @RequestParam Integer dormId,
            @RequestParam(required = false) Integer studentId
    ) {
        return messageService.getHistory(user.getId(), roleOf(user), dormId, studentId);
    }

    @GetMapping("/inquiries")
    @PreAuthorize("hasRole('OWNER')")
    public List<ConversationResponse> inquiries(@AuthenticationPrincipal StudentPrincipal owner) {
        return messageService.getOwnerInquiries(owner.getId());
    }

    private UserRole roleOf(StudentPrincipal principal) {
        if (principal.getAuthorities().stream()
                .anyMatch(authority -> authority.getAuthority().equals("ROLE_OWNER"))) {
            return UserRole.OWNER;
        }
        if (principal.getAuthorities().stream()
                .anyMatch(authority -> authority.getAuthority().equals("ROLE_STUDENT"))) {
            return UserRole.STUDENT;
        }
        throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Account role cannot use messaging");
    }
}
