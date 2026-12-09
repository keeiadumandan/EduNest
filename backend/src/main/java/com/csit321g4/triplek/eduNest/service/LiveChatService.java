package com.csit321g4.triplek.eduNest.service;

import com.csit321g4.triplek.eduNest.dto.MessageResponse;
import com.csit321g4.triplek.eduNest.entity.NotificationType;
import com.csit321g4.triplek.eduNest.entity.UserRole;
import com.csit321g4.triplek.eduNest.event.MessageSentEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import java.util.Map;

/** Live chat: delivers new messages and typing indicators instantly to both people in a conversation. */
@Service
public class LiveChatService {

    private static final Logger log = LoggerFactory.getLogger(LiveChatService.class);

    private final LiveEventService liveEvents;
    private final NotificationService notificationService;
    private final MessageService messageService;

    public LiveChatService(LiveEventService liveEvents, NotificationService notificationService, MessageService messageService) {
        this.liveEvents = liveEvents;
        this.notificationService = notificationService;
        this.messageService = messageService;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void onMessageSent(MessageSentEvent event) {
        MessageResponse message = event.message();
        // Both sides get the message: the receiver sees it appear, other tabs of the sender stay in sync.
        liveEvents.publish(event.receiverId(), "message", message);
        liveEvents.publish(message.senderId(), "message", message);
        try {
            String preview = message.content().length() > 120 ? message.content().substring(0, 119) + "…" : message.content();
            notificationService.notify(
                    event.receiverId(),
                    NotificationType.MESSAGE,
                    "New message from " + message.senderName(),
                    preview,
                    message.dormId(),
                    event.receiverIsOwner() ? message.senderId() : null);
        } catch (RuntimeException exception) {
            log.warn("Could not create a notification for message {}", message.messageId(), exception);
        }
    }

    /** Forwards "is typing" to the other person, after checking the sender may use this conversation. */
    public void typing(Integer userId, String userName, UserRole role, Integer dormId, Integer studentId) {
        Integer counterpart = messageService.resolveCounterpart(userId, role, dormId, studentId);
        liveEvents.publish(counterpart, "typing", Map.of(
                "dormId", dormId,
                "userId", userId,
                "name", userName == null ? "" : userName,
                "studentId", role == UserRole.STUDENT ? userId : studentId));
    }

    public boolean isOnline(Integer userId) {
        return liveEvents.isOnline(userId);
    }
}
