package com.csit321g4.triplek.eduNest.service;

import com.csit321g4.triplek.eduNest.dto.ConversationResponse;
import com.csit321g4.triplek.eduNest.dto.MessageRequest;
import com.csit321g4.triplek.eduNest.dto.MessageResponse;
import com.csit321g4.triplek.eduNest.entity.Dorm;
import com.csit321g4.triplek.eduNest.entity.Message;
import com.csit321g4.triplek.eduNest.entity.Student;
import com.csit321g4.triplek.eduNest.entity.UserRole;
import com.csit321g4.triplek.eduNest.event.MessageSentEvent;
import com.csit321g4.triplek.eduNest.repository.MessageRepository;
import com.csit321g4.triplek.eduNest.repository.StudentRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@Service
public class MessageService {

    private final MessageRepository messageRepository;
    private final StudentRepository studentRepository;
    private final DormService dormService;
    private final ApplicationEventPublisher events;

    public MessageService(
            MessageRepository messageRepository,
            StudentRepository studentRepository,
            DormService dormService,
            ApplicationEventPublisher events
    ) {
        this.messageRepository = messageRepository;
        this.studentRepository = studentRepository;
        this.dormService = dormService;
        this.events = events;
    }

    @Transactional
    public MessageResponse send(Integer senderId, UserRole role, MessageRequest request) {
        if (request.dormId() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Dorm ID is required");
        }
        String content = validateContent(request.content());
        Dorm dorm = dormService.getById(request.dormId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Dorm not found"));
        Student sender = studentRepository.findById(senderId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Sender account not found"));
        Student receiver;

        if (role == UserRole.STUDENT) {
            receiver = dormService.getOwner(dorm)
                    .orElseThrow(() -> new ResponseStatusException(
                            HttpStatus.CONFLICT,
                            "This listing is not linked to an owner account"
                    ));
            if (request.receiverId() != null && !request.receiverId().equals(receiver.getStudentId())) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Receiver does not own this dorm");
            }
        } else {
            if (!dormService.isOwnedBy(dorm, senderId)) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You do not own this dorm");
            }
            if (request.receiverId() == null) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Student receiver ID is required");
            }
            receiver = studentRepository.findById(request.receiverId())
                    .filter(student -> student.getRole() == UserRole.STUDENT)
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Student account not found"));
            if (!hasConversation(dorm.getDormId(), senderId, receiver.getStudentId())) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "A student must start the conversation first");
            }
        }

        Message message = new Message();
        message.setDorm(dorm);
        message.setSender(sender);
        message.setReceiver(receiver);
        message.setContent(content);
        MessageResponse response = toResponse(messageRepository.save(message));
        events.publishEvent(new MessageSentEvent(response, receiver.getStudentId(), receiver.getRole() == UserRole.OWNER));
        return response;
    }

    @Transactional(readOnly = true)
    public List<MessageResponse> getHistory(Integer userId, UserRole role, Integer dormId, Integer studentId) {
        Dorm dorm = dormService.getById(dormId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Dorm not found"));
        Integer conversationStudentId;

        if (role == UserRole.STUDENT) {
            conversationStudentId = userId;
        } else {
            if (!dormService.isOwnedBy(dorm, userId)) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You do not own this dorm");
            }
            if (studentId == null) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Student ID is required");
            }
            conversationStudentId = studentId;
        }

        Integer ownerId = dormService.getOwner(dorm)
                .map(Student::getStudentId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.CONFLICT, "Dorm has no owner account"));
        List<Message> history = messageRepository.findByDorm_DormIdOrderBySentAtAsc(dormId);
        return history.stream()
                .filter(message -> isConversationMessage(message, conversationStudentId, ownerId))
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<ConversationResponse> getOwnerInquiries(Integer ownerId) {
        Student owner = studentRepository.findById(ownerId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Owner account not found"));
        List<Message> messages = new ArrayList<>(
                messageRepository.findByDorm_Owner_StudentIdOrderBySentAtDesc(ownerId)
        );
        messages.addAll(messageRepository
                .findByDorm_OwnerIsNullAndDorm_ContactEmailIgnoreCaseOrderBySentAtDesc(owner.getEmail()));
        messages.sort((first, second) -> second.getSentAt().compareTo(first.getSentAt()));
        Map<String, ConversationResponse> conversations = new LinkedHashMap<>();
        for (Message message : messages) {
            if (!dormService.isOwnedBy(message.getDorm(), ownerId)) {
                continue;
            }
            Student student = message.getSender().getRole() == UserRole.STUDENT
                    ? message.getSender()
                    : message.getReceiver().getRole() == UserRole.STUDENT
                    ? message.getReceiver()
                    : null;
            if (student == null) {
                continue;
            }
            String key = message.getDorm().getDormId() + ":" + student.getStudentId();
            conversations.putIfAbsent(key, new ConversationResponse(
                    message.getDorm().getDormId(),
                    message.getDorm().getName(),
                    student.getStudentId(),
                    fullName(student),
                    message.getContent(),
                    message.getSentAt()
            ));
        }
        return new ArrayList<>(conversations.values());
    }

    /** Checks the same access rules as getHistory; used to authorise typing indicators. */
    @Transactional(readOnly = true)
    public Integer resolveCounterpart(Integer userId, UserRole role, Integer dormId, Integer studentId) {
        Dorm dorm = dormService.getById(dormId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Dorm not found"));
        if (role == UserRole.STUDENT) {
            return dormService.getOwner(dorm).map(Student::getStudentId)
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.CONFLICT, "Dorm has no owner account"));
        }
        if (!dormService.isOwnedBy(dorm, userId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You do not own this dorm");
        }
        if (studentId == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Student ID is required");
        }
        return studentId;
    }

    private boolean hasConversation(Integer dormId, Integer ownerId, Integer studentId) {
        return messageRepository.findByDorm_DormIdOrderBySentAtAsc(dormId).stream()
                .anyMatch(message -> isConversationMessage(message, studentId, ownerId));
    }

    private boolean isConversationMessage(Message message, Integer studentId, Integer ownerId) {
        return (Objects.equals(message.getSender().getStudentId(), studentId)
                && Objects.equals(message.getReceiver().getStudentId(), ownerId))
                || (Objects.equals(message.getSender().getStudentId(), ownerId)
                && Objects.equals(message.getReceiver().getStudentId(), studentId));
    }

    private String validateContent(String content) {
        if (content == null || content.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Message content is required");
        }
        String cleaned = content.trim();
        if (cleaned.length() > 4000) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Message must be 4000 characters or fewer");
        }
        return cleaned;
    }

    private MessageResponse toResponse(Message message) {
        return new MessageResponse(
                message.getMessageId(),
                message.getSender().getStudentId(),
                fullName(message.getSender()),
                message.getReceiver().getStudentId(),
                fullName(message.getReceiver()),
                message.getDorm().getDormId(),
                message.getContent(),
                message.getSentAt()
        );
    }

    private String fullName(Student student) {
        String firstName = student.getFirstName() == null ? "" : student.getFirstName().trim();
        String lastName = student.getLastName() == null ? "" : student.getLastName().trim();
        String name = (firstName + " " + lastName).trim();
        return name.isEmpty() ? student.getEmail() : name;
    }
}
