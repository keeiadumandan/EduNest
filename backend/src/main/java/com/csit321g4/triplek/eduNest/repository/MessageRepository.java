package com.csit321g4.triplek.eduNest.repository;

import com.csit321g4.triplek.eduNest.entity.Message;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface MessageRepository extends JpaRepository<Message, Integer> {
    List<Message> findByDorm_DormIdOrderBySentAtAsc(Integer dormId);

    List<Message> findByDorm_Owner_StudentIdOrderBySentAtDesc(Integer ownerId);

    List<Message> findByDorm_OwnerIsNullAndDorm_ContactEmailIgnoreCaseOrderBySentAtDesc(String ownerEmail);

    void deleteAllByDorm_DormId(Integer dormId);

    void deleteAllBySender_StudentIdOrReceiver_StudentId(Integer senderId, Integer receiverId);
}
