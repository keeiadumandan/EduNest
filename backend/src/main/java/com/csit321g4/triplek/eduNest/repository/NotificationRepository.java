package com.csit321g4.triplek.eduNest.repository;

import com.csit321g4.triplek.eduNest.entity.Notification;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface NotificationRepository extends JpaRepository<Notification, Integer> {
    List<Notification> findByRecipient_StudentIdOrderByCreatedAtDesc(Integer recipientId, Pageable pageable);

    long countByRecipient_StudentIdAndReadFalse(Integer recipientId);

    Optional<Notification> findByNotificationIdAndRecipient_StudentId(Integer notificationId, Integer recipientId);

    @Modifying
    @Query("update Notification n set n.read = true where n.recipient.studentId = :recipientId and n.read = false")
    int markAllRead(@Param("recipientId") Integer recipientId);
}
