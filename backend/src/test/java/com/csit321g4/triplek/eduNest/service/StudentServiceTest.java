package com.csit321g4.triplek.eduNest.service;

import com.csit321g4.triplek.eduNest.entity.Student;
import com.csit321g4.triplek.eduNest.entity.UserRole;
import com.csit321g4.triplek.eduNest.repository.DormRepository;
import com.csit321g4.triplek.eduNest.repository.MatchRepository;
import com.csit321g4.triplek.eduNest.repository.MessageRepository;
import com.csit321g4.triplek.eduNest.repository.ReviewRepository;
import com.csit321g4.triplek.eduNest.repository.SavedDormRepository;
import com.csit321g4.triplek.eduNest.repository.StudentPreferenceRepository;
import com.csit321g4.triplek.eduNest.repository.StudentRepository;
import com.csit321g4.triplek.eduNest.repository.StudyLogRepository;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class StudentServiceTest {

    @Test
    void accountDeletionIsBlockedWhenOwnerHasListings() {
        Student owner = student(7, UserRole.OWNER, "owner@example.com");
        StudentRepository studentRepository = mock(StudentRepository.class);
        DormRepository dormRepository = mock(DormRepository.class);
        MessageRepository messageRepository = mock(MessageRepository.class);
        when(studentRepository.findById(7)).thenReturn(Optional.of(owner));
        when(dormRepository.existsByOwner_StudentId(7)).thenReturn(true);

        StudentService service = createService(studentRepository, dormRepository, messageRepository);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.deleteAccount(7)
        );

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());
        verify(messageRepository, never()).deleteAllBySender_StudentIdOrReceiver_StudentId(7, 7);
        verify(studentRepository, never()).delete(owner);
    }

    @Test
    void accountDeletionRemovesStudentLinkedRecords() {
        Student student = student(7, UserRole.STUDENT, "student@example.com");
        StudentRepository studentRepository = mock(StudentRepository.class);
        DormRepository dormRepository = mock(DormRepository.class);
        MatchRepository matchRepository = mock(MatchRepository.class);
        MessageRepository messageRepository = mock(MessageRepository.class);
        ReviewRepository reviewRepository = mock(ReviewRepository.class);
        SavedDormRepository savedDormRepository = mock(SavedDormRepository.class);
        StudentPreferenceRepository preferenceRepository = mock(StudentPreferenceRepository.class);
        StudyLogRepository studyLogRepository = mock(StudyLogRepository.class);
        when(studentRepository.findById(7)).thenReturn(Optional.of(student));
        when(dormRepository.existsByOwner_StudentId(7)).thenReturn(false);

        StudentService service = new StudentService(
                studentRepository,
                dormRepository,
                matchRepository,
                messageRepository,
                reviewRepository,
                savedDormRepository,
                preferenceRepository,
                studyLogRepository
        );

        assertTrue(service.deleteAccount(7));
        verify(messageRepository).deleteAllBySender_StudentIdOrReceiver_StudentId(7, 7);
        verify(studyLogRepository).deleteAllByStudent_StudentId(7);
        verify(reviewRepository).deleteAllByStudent_StudentId(7);
        verify(savedDormRepository).deleteAllByStudent_StudentId(7);
        verify(preferenceRepository).deleteAllByStudent_StudentId(7);
        verify(matchRepository).deleteAllByStudent_StudentId(7);
        verify(studentRepository).delete(student);
    }

    @Test
    void profileUpdateChangesOnlyBasicAccountFields() {
        Student existing = student(7, UserRole.OWNER, "old@example.com");
        existing.setFirstName("Old");
        existing.setLastName("Name");
        Student request = new Student();
        request.setFirstName(" New ");
        request.setLastName(" Person ");
        request.setEmail("NEW@example.com");
        request.setRole(UserRole.STUDENT);

        StudentRepository studentRepository = mock(StudentRepository.class);
        when(studentRepository.findById(7)).thenReturn(Optional.of(existing));
        when(studentRepository.existsByEmailIgnoreCase("new@example.com")).thenReturn(false);
        when(studentRepository.saveAndFlush(existing)).thenReturn(existing);

        StudentService service = createService(studentRepository, mock(DormRepository.class), mock(MessageRepository.class));
        Student updated = service.update(7, request).orElseThrow();

        assertEquals("New", updated.getFirstName());
        assertEquals("Person", updated.getLastName());
        assertEquals("new@example.com", updated.getEmail());
        assertEquals(UserRole.OWNER, updated.getRole());
    }

    private StudentService createService(
            StudentRepository studentRepository,
            DormRepository dormRepository,
            MessageRepository messageRepository
    ) {
        return new StudentService(
                studentRepository,
                dormRepository,
                mock(MatchRepository.class),
                messageRepository,
                mock(ReviewRepository.class),
                mock(SavedDormRepository.class),
                mock(StudentPreferenceRepository.class),
                mock(StudyLogRepository.class)
        );
    }

    private Student student(Integer id, UserRole role, String email) {
        Student student = new Student();
        student.setStudentId(id);
        student.setRole(role);
        student.setEmail(email);
        return student;
    }
}
