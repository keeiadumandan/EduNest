package com.csit321g4.triplek.eduNest.dto;

import com.csit321g4.triplek.eduNest.entity.Notification;
import com.csit321g4.triplek.eduNest.entity.NotificationType;

import java.time.LocalDateTime;

public record NotificationResponse(
        Integer notificationId,
        NotificationType type,
        String title,
        String body,
        Integer dormId,
        Integer relatedStudentId,
        boolean read,
        LocalDateTime createdAt
) {
    public static NotificationResponse from(Notification notification) {
        return new NotificationResponse(
                notification.getNotificationId(),
                notification.getType(),
                notification.getTitle(),
                notification.getBody(),
                notification.getDormId(),
                notification.getRelatedStudentId(),
                notification.isRead(),
                notification.getCreatedAt()
        );
    }
}
