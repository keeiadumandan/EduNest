package com.csit321g4.triplek.eduNest.service;

import com.csit321g4.triplek.eduNest.entity.StudentPreference;
import com.csit321g4.triplek.eduNest.event.PreferenceSavedEvent;
import com.csit321g4.triplek.eduNest.repository.StudentPreferenceRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
import java.util.Optional;

@Service
public class StudentPreferenceService {

    private final StudentPreferenceRepository repo;
    private final ApplicationEventPublisher events;

    public StudentPreferenceService(StudentPreferenceRepository repo, ApplicationEventPublisher events) {
        this.repo = repo;
        this.events = events;
    }

    @Transactional
    public StudentPreference create(StudentPreference studentPreference) {
        StudentPreference saved = repo.save(studentPreference);
        publishSaved(saved);
        return saved;
    }

    public List<StudentPreference> getAll() {
        return repo.findAll();
    }

    public Optional<StudentPreference> getById(Integer id) {
        return repo.findById(id);
    }

    @Transactional
    public Optional<StudentPreference> update(Integer id, StudentPreference newData) {
        return repo.findById(id).map(x -> {
            x.setStudent(newData.getStudent());
            x.setStyle(newData.getStyle());
            x.setPreferredNoiseLevel(newData.getPreferredNoiseLevel());
            x.setNeedsSharedStudySpace(newData.getNeedsSharedStudySpace());
            x.setStudyStartHour(newData.getStudyStartHour());
            x.setStudyEndHour(newData.getStudyEndHour());
            x.setBudgetMax(newData.getBudgetMax());
            x.setMaxDistanceKm(newData.getMaxDistanceKm());
            StudentPreference saved = repo.save(x);
            publishSaved(saved);
            return saved;
        });
    }

    private void publishSaved(StudentPreference preference) {
        if (preference.getStudent() != null && preference.getStudent().getStudentId() != null) {
            events.publishEvent(new PreferenceSavedEvent(preference.getStudent().getStudentId()));
        }
    }

    public boolean delete(Integer id) {
        if (repo.existsById(id)) {
            repo.deleteById(id);
            return true;
        }
        return false;
    }
}