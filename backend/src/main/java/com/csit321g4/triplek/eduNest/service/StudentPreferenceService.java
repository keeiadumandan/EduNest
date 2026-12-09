package com.csit321g4.triplek.eduNest.service;

import com.csit321g4.triplek.eduNest.entity.StudentPreference;
import com.csit321g4.triplek.eduNest.entity.Student;
import com.csit321g4.triplek.eduNest.event.PreferenceSavedEvent;
import com.csit321g4.triplek.eduNest.repository.StudentPreferenceRepository;
import com.csit321g4.triplek.eduNest.repository.StudentRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

@Service
public class StudentPreferenceService {

    private final StudentPreferenceRepository repo;
    private final StudentRepository studentRepository;
    private final ApplicationEventPublisher events;

    public StudentPreferenceService(StudentPreferenceRepository repo, StudentRepository studentRepository,
                                    ApplicationEventPublisher events) {
        this.repo = repo;
        this.studentRepository = studentRepository;
        this.events = events;
    }

    @Transactional
    public StudentPreference create(StudentPreference studentPreference, Integer studentId) {
        studentPreference.setStudent(findStudent(studentId));
        StudentPreference saved = repo.save(studentPreference);
        publishSaved(saved);
        return saved;
    }

    public List<StudentPreference> getAll(Integer studentId) {
        return repo.findByStudent_StudentIdOrderByUpdatedAtDesc(studentId);
    }

    public Optional<StudentPreference> getById(Integer id, Integer studentId) {
        return repo.findById(id).filter(preference -> isOwnedBy(preference, studentId));
    }

    @Transactional
    public Optional<StudentPreference> update(Integer id, StudentPreference newData, Integer studentId) {
        Optional<StudentPreference> existing = repo.findById(id);
        if (existing.isEmpty()) {
            return Optional.empty();
        }

        StudentPreference preference = existing.get();
        requireOwner(preference, studentId);
        preference.setStyle(newData.getStyle());
        preference.setPreferredNoiseLevel(newData.getPreferredNoiseLevel());
        preference.setNeedsSharedStudySpace(newData.getNeedsSharedStudySpace());
        preference.setStudyStartHour(newData.getStudyStartHour());
        preference.setStudyEndHour(newData.getStudyEndHour());
        preference.setBudgetMax(newData.getBudgetMax());
        preference.setMaxDistanceKm(newData.getMaxDistanceKm());
        StudentPreference saved = repo.save(preference);
        publishSaved(saved);
        return Optional.of(saved);
    }

    /** Lets match notifications re-check this student's matches once the change is committed. */
    private void publishSaved(StudentPreference preference) {
        if (preference != null && preference.getStudent() != null && preference.getStudent().getStudentId() != null) {
            events.publishEvent(new PreferenceSavedEvent(preference.getStudent().getStudentId()));
        }
    }

    public boolean delete(Integer id, Integer studentId) {
        Optional<StudentPreference> existing = repo.findById(id);
        if (existing.isEmpty()) {
            return false;
        }

        requireOwner(existing.get(), studentId);
        repo.delete(existing.get());
        return true;
    }

    private Student findStudent(Integer studentId) {
        return studentRepository.findById(studentId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Student account not found"));
    }

    private boolean isOwnedBy(StudentPreference preference, Integer studentId) {
        return preference.getStudent() != null
                && Objects.equals(preference.getStudent().getStudentId(), studentId);
    }

    private void requireOwner(StudentPreference preference, Integer studentId) {
        if (!isOwnedBy(preference, studentId)) {
            throw new AccessDeniedException("You do not own this learner profile");
        }
    }
}