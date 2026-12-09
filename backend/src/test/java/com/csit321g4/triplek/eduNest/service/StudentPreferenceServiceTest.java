package com.csit321g4.triplek.eduNest.service;

import com.csit321g4.triplek.eduNest.entity.Student;
import com.csit321g4.triplek.eduNest.entity.StudentPreference;
import com.csit321g4.triplek.eduNest.repository.StudentPreferenceRepository;
import com.csit321g4.triplek.eduNest.repository.StudentRepository;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.access.AccessDeniedException;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class StudentPreferenceServiceTest {

    @Test
    void createUsesAuthenticatedStudentInsteadOfStudentFromRequest() {
        Student authenticatedStudent = student(7);
        Student otherStudent = student(8);
        StudentPreference request = new StudentPreference();
        request.setStudent(otherStudent);

        StudentPreferenceRepository preferenceRepository = mock(StudentPreferenceRepository.class);
        StudentRepository studentRepository = mock(StudentRepository.class);
        when(studentRepository.findById(7)).thenReturn(Optional.of(authenticatedStudent));
        when(preferenceRepository.save(request)).thenReturn(request);

        StudentPreferenceService service = new StudentPreferenceService(preferenceRepository, studentRepository, mock(ApplicationEventPublisher.class));
        service.create(request, 7);

        assertSame(authenticatedStudent, request.getStudent());
        verify(preferenceRepository).save(request);
    }

    @Test
    void updateRejectsAnotherStudentsPreference() {
        StudentPreference existing = new StudentPreference();
        existing.setStudent(student(8));

        StudentPreferenceRepository preferenceRepository = mock(StudentPreferenceRepository.class);
        StudentRepository studentRepository = mock(StudentRepository.class);
        when(preferenceRepository.findById(1)).thenReturn(Optional.of(existing));

        StudentPreferenceService service = new StudentPreferenceService(preferenceRepository, studentRepository, mock(ApplicationEventPublisher.class));

        assertThrows(AccessDeniedException.class, () -> service.update(1, new StudentPreference(), 7));
    }

    private Student student(Integer id) {
        Student student = new Student();
        student.setStudentId(id);
        return student;
    }
}
