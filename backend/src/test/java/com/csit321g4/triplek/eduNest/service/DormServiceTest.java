package com.csit321g4.triplek.eduNest.service;

import com.csit321g4.triplek.eduNest.entity.Dorm;
import com.csit321g4.triplek.eduNest.entity.Student;
import com.csit321g4.triplek.eduNest.entity.UserRole;
import com.csit321g4.triplek.eduNest.repository.DormRepository;
import com.csit321g4.triplek.eduNest.repository.MessageRepository;
import com.csit321g4.triplek.eduNest.repository.SavedDormRepository;
import com.csit321g4.triplek.eduNest.repository.StudentRepository;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class DormServiceTest {

    @Test
    void updateRejectsDormWithoutPersistedOwnerEvenWhenContactEmailMatches() {
        Dorm dorm = new Dorm();
        dorm.setDormId(1);
        dorm.setContactEmail("owner@example.com");
        Student account = owner(7, "owner@example.com");

        DormRepository dormRepository = mock(DormRepository.class);
        SavedDormRepository savedDormRepository = mock(SavedDormRepository.class);
        StudentRepository studentRepository = mock(StudentRepository.class);
        MessageRepository messageRepository = mock(MessageRepository.class);
        when(dormRepository.findById(1)).thenReturn(Optional.of(dorm));
        when(studentRepository.findByEmailIgnoreCase("owner@example.com"))
                .thenReturn(Optional.of(account));

        DormService service = new DormService(
                dormRepository,
                savedDormRepository,
                studentRepository,
                messageRepository,
                mock(com.csit321g4.triplek.eduNest.repository.MatchRepository.class),
                mock(org.springframework.context.ApplicationEventPublisher.class)
        );

        assertThrows(AccessDeniedException.class, () -> service.update(1, new Dorm(), 7));
        verify(dormRepository, never()).save(dorm);
    }

    @Test
    void deleteRejectsDormWithoutPersistedOwnerEvenWhenContactEmailMatches() {
        Dorm dorm = new Dorm();
        dorm.setDormId(1);
        dorm.setContactEmail("owner@example.com");
        Student account = owner(7, "owner@example.com");

        DormRepository dormRepository = mock(DormRepository.class);
        SavedDormRepository savedDormRepository = mock(SavedDormRepository.class);
        StudentRepository studentRepository = mock(StudentRepository.class);
        MessageRepository messageRepository = mock(MessageRepository.class);
        when(dormRepository.findById(1)).thenReturn(Optional.of(dorm));
        when(studentRepository.findByEmailIgnoreCase("owner@example.com"))
                .thenReturn(Optional.of(account));

        DormService service = new DormService(
                dormRepository,
                savedDormRepository,
                studentRepository,
                messageRepository,
                mock(com.csit321g4.triplek.eduNest.repository.MatchRepository.class),
                mock(org.springframework.context.ApplicationEventPublisher.class)
        );

        assertThrows(AccessDeniedException.class, () -> service.delete(1, 7));
        verify(dormRepository, never()).deleteById(1);
        verify(savedDormRepository, never()).deleteAllByDorm_DormId(1);
        verify(messageRepository, never()).deleteAllByDorm_DormId(1);
    }

    private Student owner(Integer id, String email) {
        Student owner = new Student();
        owner.setStudentId(id);
        owner.setEmail(email);
        owner.setRole(UserRole.OWNER);
        return owner;
    }
}
