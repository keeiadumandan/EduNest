package com.csit321g4.triplek.eduNest.service;

import com.csit321g4.triplek.eduNest.entity.Dorm;
import com.csit321g4.triplek.eduNest.entity.Student;
import com.csit321g4.triplek.eduNest.entity.UserRole;
import com.csit321g4.triplek.eduNest.event.DormSavedEvent;
import com.csit321g4.triplek.eduNest.repository.DormRepository;
import com.csit321g4.triplek.eduNest.repository.MatchRepository;
import com.csit321g4.triplek.eduNest.repository.MessageRepository;
import com.csit321g4.triplek.eduNest.repository.SavedDormRepository;
import com.csit321g4.triplek.eduNest.repository.StudentRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import java.util.List;
import java.util.Optional;
import java.util.Objects;

@Service
public class DormService {

    private final DormRepository repo;
    private final SavedDormRepository savedDormRepository;
    private final StudentRepository studentRepository;
    private final MessageRepository messageRepository;
    private final MatchRepository matchRepository;
    private final ApplicationEventPublisher events;

    public DormService(
            DormRepository repo,
            SavedDormRepository savedDormRepository,
            StudentRepository studentRepository,
            MessageRepository messageRepository,
            MatchRepository matchRepository,
            ApplicationEventPublisher events
    ) {
        this.repo = repo;
        this.savedDormRepository = savedDormRepository;
        this.studentRepository = studentRepository;
        this.messageRepository = messageRepository;
        this.matchRepository = matchRepository;
        this.events = events;
    }

    @Transactional
    public Dorm create(Dorm dorm, Integer ownerId) {
        validateCoordinates(dorm);
        Student owner = studentRepository.findById(ownerId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Owner account not found"));
        dorm.setOwner(owner);
        dorm.setImageUrl(blankToNull(dorm.getImageUrl()));
        Dorm saved = repo.save(dorm);
        events.publishEvent(new DormSavedEvent(saved.getDormId(), true));
        return saved;
    }

    public List<Dorm> getAll() {
        return repo.findAll();
    }

    public Optional<Dorm> getById(Integer id) {
        return repo.findById(id);
    }

    @Transactional
    public Optional<Dorm> update(Integer id, Dorm newData, Integer ownerId) {
        Optional<Dorm> existing = repo.findById(id);
        if (existing.isEmpty()) {
            return Optional.empty();
        }

        Dorm dorm = existing.get();
        requireOwner(dorm, ownerId);
        validateCoordinates(newData);
        dorm.setName(newData.getName());
        dorm.setAddress(newData.getAddress());
        dorm.setDistanceToCampusKm(newData.getDistanceToCampusKm());
        dorm.setBasePrice(newData.getBasePrice());
        dorm.setLatitude(newData.getLatitude());
        dorm.setLongitude(newData.getLongitude());
        dorm.setOverallNoiseLevel(newData.getOverallNoiseLevel());
        dorm.setContactEmail(newData.getContactEmail());
        dorm.setImageUrl(blankToNull(newData.getImageUrl()));
        Dorm saved = repo.save(dorm);
        events.publishEvent(new DormSavedEvent(saved.getDormId(), false));
        return Optional.of(saved);
    }

    @Transactional
    public boolean delete(Integer id, Integer ownerId) {
        Optional<Dorm> existing = repo.findById(id);
        if (existing.isEmpty()) {
            return false;
        }

        requireOwner(existing.get(), ownerId);
        messageRepository.deleteAllByDorm_DormId(id);
        savedDormRepository.deleteAllByDorm_DormId(id);
        matchRepository.deleteAllByDorm_DormId(id);
        repo.deleteById(id);
        return true;
    }

    public Optional<Student> getOwner(Dorm dorm) {
        if (dorm.getOwner() != null) {
            return Optional.of(dorm.getOwner());
        }
        if (dorm.getContactEmail() == null || dorm.getContactEmail().isBlank()) {
            return Optional.empty();
        }
        return studentRepository.findByEmailIgnoreCase(dorm.getContactEmail().trim())
                .filter(account -> account.getRole() == UserRole.OWNER);
    }

    public boolean isOwnedBy(Dorm dorm, Integer ownerId) {
        if (dorm.getOwner() != null) {
            return Objects.equals(dorm.getOwner().getStudentId(), ownerId);
        }
        return getOwner(dorm).map(owner -> Objects.equals(owner.getStudentId(), ownerId)).orElse(false);
    }

    public Optional<Dorm> getByIdOwnedBy(Integer dormId, Integer ownerId) {
        return repo.findById(dormId).filter(dorm -> isExplicitlyOwnedBy(dorm, ownerId));
    }

    private void requireOwner(Dorm dorm, Integer ownerId) {
        if (!isExplicitlyOwnedBy(dorm, ownerId)) {
            throw new AccessDeniedException("You do not own this dorm");
        }
    }

    private boolean isExplicitlyOwnedBy(Dorm dorm, Integer ownerId) {
        return dorm.getOwner() != null
                && ownerId != null
                && Objects.equals(dorm.getOwner().getStudentId(), ownerId);
    }

    private static String blankToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        String trimmed = value.trim();
        if (!trimmed.startsWith("https://") && !trimmed.startsWith("http://") && !trimmed.startsWith("/")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Photo URL must start with http:// or https://");
        }
        return trimmed;
    }

    private void validateCoordinates(Dorm dorm) {
        if ((dorm.getLatitude() == null) != (dorm.getLongitude() == null)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Latitude and longitude must both be provided"
            );
        }
        if (dorm.getLatitude() != null
                && (dorm.getLatitude().compareTo(new java.math.BigDecimal("-90")) < 0
                || dorm.getLatitude().compareTo(new java.math.BigDecimal("90")) > 0)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Latitude must be between -90 and 90");
        }
        if (dorm.getLongitude() != null
                && (dorm.getLongitude().compareTo(new java.math.BigDecimal("-180")) < 0
                || dorm.getLongitude().compareTo(new java.math.BigDecimal("180")) > 0)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Longitude must be between -180 and 180");
        }
    }
}