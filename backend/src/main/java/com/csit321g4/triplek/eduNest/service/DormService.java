package com.csit321g4.triplek.eduNest.service;

import com.csit321g4.triplek.eduNest.entity.Dorm;
import com.csit321g4.triplek.eduNest.entity.Student;
import com.csit321g4.triplek.eduNest.entity.UserRole;
import com.csit321g4.triplek.eduNest.repository.DormRepository;
import com.csit321g4.triplek.eduNest.repository.MessageRepository;
import com.csit321g4.triplek.eduNest.repository.SavedDormRepository;
import com.csit321g4.triplek.eduNest.repository.StudentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class DormService {

    private final DormRepository repo;
    private final SavedDormRepository savedDormRepository;
    private final StudentRepository studentRepository;
    private final MessageRepository messageRepository;

    public DormService(
            DormRepository repo,
            SavedDormRepository savedDormRepository,
            StudentRepository studentRepository,
            MessageRepository messageRepository
    ) {
        this.repo = repo;
        this.savedDormRepository = savedDormRepository;
        this.studentRepository = studentRepository;
        this.messageRepository = messageRepository;
    }

    public Dorm create(Dorm dorm, Integer ownerId) {
        validateCoordinates(dorm);
        Student owner = studentRepository.findById(ownerId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Owner account not found"));
        dorm.setOwner(owner);
        return repo.save(dorm);
    }

    public List<Dorm> getAll() {
        List<Dorm> dorms = repo.findAll();
        Map<String, Student> ownersByEmail = studentRepository.findAllByRole(UserRole.OWNER)
                .stream()
                .collect(Collectors.toMap(
                        owner -> owner.getEmail().toLowerCase(Locale.ROOT),
                        Function.identity(),
                        (first, second) -> first
                ));
        dorms.stream()
                .filter(dorm -> dorm.getOwner() == null && dorm.getContactEmail() != null)
                .forEach(dorm -> {
                    Student owner = ownersByEmail.get(dorm.getContactEmail().trim().toLowerCase(Locale.ROOT));
                    if (owner != null) {
                        dorm.setOwner(owner);
                    }
                });
        return dorms;
    }

    public Optional<Dorm> getById(Integer id) {
        return repo.findById(id);
    }

    @Transactional
    public Optional<Dorm> update(Integer id, Dorm newData, Integer ownerId) {
        validateCoordinates(newData);
        return repo.findById(id).filter(dorm -> isOwnedBy(dorm, ownerId)).map(d -> {
            d.setName(newData.getName());
            d.setAddress(newData.getAddress());
            d.setDistanceToCampusKm(newData.getDistanceToCampusKm());
            d.setBasePrice(newData.getBasePrice());
            d.setLatitude(newData.getLatitude());
            d.setLongitude(newData.getLongitude());
            d.setOverallNoiseLevel(newData.getOverallNoiseLevel());
            d.setContactEmail(newData.getContactEmail());
            if (d.getOwner() == null) {
                studentRepository.findById(ownerId).ifPresent(d::setOwner);
            }
            return repo.save(d);
        });
    }

    @Transactional
    public boolean delete(Integer id, Integer ownerId) {
        Optional<Dorm> dorm = repo.findById(id).filter(value -> isOwnedBy(value, ownerId));
        if (dorm.isPresent()) {
            messageRepository.deleteAllByDorm_DormId(id);
            savedDormRepository.deleteAllByDorm_DormId(id);
            repo.deleteById(id);
            return true;
        }
        return false;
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
        return repo.findById(dormId).filter(dorm -> isOwnedBy(dorm, ownerId));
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