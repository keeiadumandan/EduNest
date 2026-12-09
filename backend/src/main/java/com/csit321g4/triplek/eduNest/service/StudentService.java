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
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;

@Service
public class StudentService {

    private final StudentRepository repo;
    private final DormRepository dormRepository;
    private final MatchRepository matchRepository;
    private final MessageRepository messageRepository;
    private final ReviewRepository reviewRepository;
    private final SavedDormRepository savedDormRepository;
    private final StudentPreferenceRepository preferenceRepository;
    private final StudyLogRepository studyLogRepository;

    public StudentService(
            StudentRepository repo,
            DormRepository dormRepository,
            MatchRepository matchRepository,
            MessageRepository messageRepository,
            ReviewRepository reviewRepository,
            SavedDormRepository savedDormRepository,
            StudentPreferenceRepository preferenceRepository,
            StudyLogRepository studyLogRepository
    ) {
        this.repo = repo;
        this.dormRepository = dormRepository;
        this.matchRepository = matchRepository;
        this.messageRepository = messageRepository;
        this.reviewRepository = reviewRepository;
        this.savedDormRepository = savedDormRepository;
        this.preferenceRepository = preferenceRepository;
        this.studyLogRepository = studyLogRepository;
    }

    public List<Student> getAll() {
        return repo.findAllByRole(UserRole.STUDENT);
    }

    public Optional<Student> getById(Integer id) {
        return repo.findById(id);
    }

    @Transactional
    public Optional<Student> update(Integer id, Student newData) {
        Optional<Student> existing = repo.findById(id);
        if (existing.isEmpty()) {
            return Optional.empty();
        }

        Student student = existing.get();
        String email = normalizeEmail(newData.getEmail());
        if (!email.equalsIgnoreCase(student.getEmail()) && repo.existsByEmailIgnoreCase(email)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "An account with this email already exists");
        }

        student.setFirstName(cleanName(newData.getFirstName(), "First name"));
        student.setLastName(cleanName(newData.getLastName(), "Last name"));
        student.setEmail(email);
        try {
            return Optional.of(repo.saveAndFlush(student));
        } catch (DataIntegrityViolationException exception) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "An account with this email already exists");
        }
    }

    @Transactional
    public boolean deleteAccount(Integer id) {
        Optional<Student> existing = repo.findById(id);
        if (existing.isEmpty()) {
            return false;
        }

        Student student = existing.get();
        if (hasDormListings(student)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Delete all your dorm listings before deleting your account"
            );
        }

        messageRepository.deleteAllBySender_StudentIdOrReceiver_StudentId(id, id);
        studyLogRepository.deleteAllByStudent_StudentId(id);
        reviewRepository.deleteAllByStudent_StudentId(id);
        savedDormRepository.deleteAllByStudent_StudentId(id);
        preferenceRepository.deleteAllByStudent_StudentId(id);
        matchRepository.deleteAllByStudent_StudentId(id);
        repo.delete(student);
        return true;
    }

    private boolean hasDormListings(Student student) {
        if (dormRepository.existsByOwner_StudentId(student.getStudentId())) {
            return true;
        }
        if (student.getRole() != UserRole.OWNER || student.getEmail() == null) {
            return false;
        }

        String email = student.getEmail().trim().toLowerCase(Locale.ROOT);
        return dormRepository.findAllByOwnerIsNull().stream()
                .map(dorm -> dorm.getContactEmail())
                .filter(Objects::nonNull)
                .map(contactEmail -> contactEmail.trim().toLowerCase(Locale.ROOT))
                .anyMatch(email::equals);
    }

    private String normalizeEmail(String email) {
        if (email == null || email.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Email is required");
        }
        String normalized = email.trim().toLowerCase(Locale.ROOT);
        if (normalized.length() > 254 || !normalized.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "A valid email is required");
        }
        return normalized;
    }

    private String cleanName(String name, String label) {
        if (name == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, label + " is required");
        }
        String cleaned = name.trim();
        if (cleaned.isEmpty() || cleaned.length() > 100) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    label + " must be between 1 and 100 characters"
            );
        }
        return cleaned;
    }
}