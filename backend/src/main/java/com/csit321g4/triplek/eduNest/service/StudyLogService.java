package com.csit321g4.triplek.eduNest.service;

import com.csit321g4.triplek.eduNest.dto.StudyLogRequest;
import com.csit321g4.triplek.eduNest.dto.StudyLogResponse;
import com.csit321g4.triplek.eduNest.entity.Student;
import com.csit321g4.triplek.eduNest.entity.StudyLog;
import com.csit321g4.triplek.eduNest.repository.StudentRepository;
import com.csit321g4.triplek.eduNest.repository.StudyLogRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Service
public class StudyLogService {

    private final StudyLogRepository studyLogRepository;
    private final StudentRepository studentRepository;

    public StudyLogService(StudyLogRepository studyLogRepository, StudentRepository studentRepository) {
        this.studyLogRepository = studyLogRepository;
        this.studentRepository = studentRepository;
    }

    @Transactional
    public StudyLogResponse create(Integer studentId, StudyLogRequest request) {
        String subject = validateSubject(request.subject());
        BigDecimal hours = request.hours();
        if (hours == null || hours.compareTo(BigDecimal.ZERO) <= 0 || hours.compareTo(new BigDecimal("24")) > 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Hours must be greater than 0 and no more than 24");
        }
        BigDecimal gpa = request.gpa();
        if (gpa == null || gpa.compareTo(BigDecimal.ZERO) < 0 || gpa.compareTo(new BigDecimal("5")) > 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "GPA must be between 0 and 5");
        }
        if (request.studyDate() == null || request.studyDate().isAfter(LocalDate.now())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Study date is required and cannot be in the future");
        }
        Student student = studentRepository.findById(studentId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Student account not found"));

        StudyLog log = new StudyLog();
        log.setStudent(student);
        log.setSubject(subject);
        log.setHours(hours);
        log.setGpa(gpa);
        log.setStudyDate(request.studyDate());
        return toResponse(studyLogRepository.save(log));
    }

    @Transactional(readOnly = true)
    public List<StudyLogResponse> getByStudent(Integer studentId) {
        return studyLogRepository.findByStudent_StudentIdOrderByStudyDateDescStudyLogIdDesc(studentId)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    private String validateSubject(String subject) {
        if (subject == null || subject.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Subject is required");
        }
        String cleaned = subject.trim();
        if (cleaned.length() > 120) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Subject must be 120 characters or fewer");
        }
        return cleaned;
    }

    private StudyLogResponse toResponse(StudyLog log) {
        return new StudyLogResponse(
                log.getStudyLogId(),
                log.getSubject(),
                log.getHours(),
                log.getGpa(),
                log.getStudyDate()
        );
    }
}
