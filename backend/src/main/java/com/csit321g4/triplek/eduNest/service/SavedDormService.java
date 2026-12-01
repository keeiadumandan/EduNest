package com.csit321g4.triplek.eduNest.service;

import com.csit321g4.triplek.eduNest.dto.DormDetailsResponse;
import com.csit321g4.triplek.eduNest.entity.Dorm;
import com.csit321g4.triplek.eduNest.entity.SavedDorm;
import com.csit321g4.triplek.eduNest.entity.Student;
import com.csit321g4.triplek.eduNest.repository.DormRepository;
import com.csit321g4.triplek.eduNest.repository.SavedDormRepository;
import com.csit321g4.triplek.eduNest.repository.StudentRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class SavedDormService {

    private final SavedDormRepository savedDormRepository;
    private final StudentRepository studentRepository;
    private final DormRepository dormRepository;
    private final DormDetailsService dormDetailsService;

    public SavedDormService(
            SavedDormRepository savedDormRepository,
            StudentRepository studentRepository,
            DormRepository dormRepository,
            DormDetailsService dormDetailsService
    ) {
        this.savedDormRepository = savedDormRepository;
        this.studentRepository = studentRepository;
        this.dormRepository = dormRepository;
        this.dormDetailsService = dormDetailsService;
    }

    @Transactional(readOnly = true)
    public List<DormDetailsResponse> getSavedDorms(Integer studentId) {
        List<Dorm> dorms = savedDormRepository.findAllByStudent_StudentIdOrderBySavedAtDesc(studentId)
                .stream()
                .map(SavedDorm::getDorm)
                .toList();
        var responses = dormDetailsService.toResponses(dorms);
        return dorms.stream().map(dorm -> responses.get(dorm.getDormId())).toList();
    }

    @Transactional
    public DormDetailsResponse save(Integer studentId, Integer dormId) {
        if (savedDormRepository.findByStudent_StudentIdAndDorm_DormId(studentId, dormId).isPresent()) {
            return getDormDetails(dormId);
        }

        Student student = studentRepository.findById(studentId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Student account not found"));
        Dorm dorm = dormRepository.findById(dormId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Dorm not found"));

        SavedDorm savedDorm = new SavedDorm();
        savedDorm.setStudent(student);
        savedDorm.setDorm(dorm);
        savedDormRepository.save(savedDorm);
        return getDormDetails(dormId);
    }

    @Transactional
    public void remove(Integer studentId, Integer dormId) {
        savedDormRepository.findByStudent_StudentIdAndDorm_DormId(studentId, dormId)
                .ifPresent(savedDormRepository::delete);
    }

    private DormDetailsResponse getDormDetails(Integer dormId) {
        Dorm dorm = dormRepository.findById(dormId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Dorm not found"));
        return dormDetailsService.toResponses(List.of(dorm)).get(dormId);
    }
}
