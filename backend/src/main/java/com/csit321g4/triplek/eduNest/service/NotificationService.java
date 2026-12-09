package com.csit321g4.triplek.eduNest.service;

import com.csit321g4.triplek.eduNest.dto.NotificationResponse;
import com.csit321g4.triplek.eduNest.entity.Notification;
import com.csit321g4.triplek.eduNest.entity.NotificationType;
import com.csit321g4.triplek.eduNest.repository.NotificationRepository;
import com.csit321g4.triplek.eduNest.repository.StudentRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;

@Service
public class NotificationService {

    static final int PAGE_SIZE = 50;

    private final NotificationRepository repository;
    private final StudentRepository studentRepository;
    private final LiveEventService liveEvents;

    public NotificationService(
            NotificationRepository repository,
            StudentRepository studentRepository,
            LiveEventService liveEvents
    ) {
        this.repository = repository;
        this.studentRepository = studentRepository;
        this.liveEvents = liveEvents;
    }

    /** Saves a notification and pushes it to the recipient's open tabs once the transaction commits. */
    @Transactional
    public NotificationResponse notify(
            Integer recipientId,
            NotificationType type,
            String title,
            String body,
            Integer dormId,
            Integer relatedStudentId
    ) {
        Notification notification = new Notification();
        notification.setRecipient(studentRepository.getReferenceById(recipientId));
        notification.setType(type);
        notification.setTitle(truncate(title, 200));
        notification.setBody(truncate(body, 1000));
        notification.setDormId(dormId);
        notification.setRelatedStudentId(relatedStudentId);
        NotificationResponse response = NotificationResponse.from(repository.save(notification));
        afterCommit(() -> {
            liveEvents.publish(recipientId, "notification", response);
            liveEvents.publish(recipientId, "unread-count", Map.of("count", unreadCount(recipientId)));
        });
        return response;
    }

    @Transactional(readOnly = true)
    public List<NotificationResponse> list(Integer recipientId) {
        return repository.findByRecipient_StudentIdOrderByCreatedAtDesc(recipientId, PageRequest.of(0, PAGE_SIZE))
                .stream().map(NotificationResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public long unreadCount(Integer recipientId) {
        return repository.countByRecipient_StudentIdAndReadFalse(recipientId);
    }

    @Transactional
    public NotificationResponse markRead(Integer recipientId, Integer notificationId) {
        Notification notification = repository.findByNotificationIdAndRecipient_StudentId(notificationId, recipientId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Notification not found"));
        notification.setRead(true);
        return NotificationResponse.from(notification);
    }

    @Transactional
    public void markAllRead(Integer recipientId) {
        repository.markAllRead(recipientId);
    }

    static void afterCommit(Runnable action) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    action.run();
                }
            });
        } else {
            action.run();
        }
    }

    private static String truncate(String value, int max) {
        return value == null || value.length() <= max ? value : value.substring(0, max - 1) + "…";
    }
}
