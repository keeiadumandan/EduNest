package com.csit321g4.triplek.eduNest.service;

import com.csit321g4.triplek.eduNest.dto.StudyLogRequest;
import com.csit321g4.triplek.eduNest.dto.StudyLogResponse;
import com.csit321g4.triplek.eduNest.entity.Student;
import com.csit321g4.triplek.eduNest.entity.StudyLog;
import com.csit321g4.triplek.eduNest.repository.StudentRepository;
import com.csit321g4.triplek.eduNest.repository.StudyLogRepository;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class StudyLogServiceTest {

    @Test
    void savesAndReturnsGpaForStudyLog() {
        Student student = new Student();
        student.setStudentId(7);
        StudyLogRepository studyLogRepository = mock(StudyLogRepository.class);
        StudentRepository studentRepository = mock(StudentRepository.class);
        when(studentRepository.findById(7)).thenReturn(Optional.of(student));
        when(studyLogRepository.save(any(StudyLog.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        StudyLogService service = new StudyLogService(studyLogRepository, studentRepository);
        StudyLogRequest request = new StudyLogRequest(
                "Mathematics",
                new BigDecimal("2.50"),
                new BigDecimal("3.75"),
                LocalDate.now()
        );

        StudyLogResponse response = service.create(7, request);

        assertEquals(0, response.gpa().compareTo(new BigDecimal("3.75")));
    }

    @Test
    void rejectsGpaAboveFive() {
        StudyLogService service = new StudyLogService(
                mock(StudyLogRepository.class),
                mock(StudentRepository.class)
        );
        StudyLogRequest request = new StudyLogRequest(
                "Mathematics",
                new BigDecimal("2"),
                new BigDecimal("5.01"),
                LocalDate.now()
        );

        assertThrows(ResponseStatusException.class, () -> service.create(7, request));
    }
}
