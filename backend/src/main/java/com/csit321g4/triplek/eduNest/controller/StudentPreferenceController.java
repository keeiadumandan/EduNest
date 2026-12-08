package com.csit321g4.triplek.eduNest.controller;

import com.csit321g4.triplek.eduNest.entity.StudentPreference;
import com.csit321g4.triplek.eduNest.security.StudentPrincipal;
import com.csit321g4.triplek.eduNest.service.StudentPreferenceService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/studentpreferences")
@CrossOrigin(origins = "http://localhost:5173")
@PreAuthorize("hasRole('STUDENT')")
public class StudentPreferenceController {

    private final StudentPreferenceService service;

    public StudentPreferenceController(StudentPreferenceService service) {
        this.service = service;
    }

    @PostMapping
    public StudentPreference create(
            @RequestBody StudentPreference studentPreference,
            @AuthenticationPrincipal StudentPrincipal student
    ) {
        return service.create(studentPreference, student.getId());
    }

    @GetMapping
    public List<StudentPreference> getAll(@AuthenticationPrincipal StudentPrincipal student) {
        return service.getAll(student.getId());
    }

    @GetMapping("/{id}")
    public ResponseEntity<StudentPreference> getById(
            @PathVariable Integer id,
            @AuthenticationPrincipal StudentPrincipal student
    ) {
        return service.getById(id, student.getId())
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PutMapping("/{id}")
    public ResponseEntity<StudentPreference> update(
            @PathVariable Integer id,
            @RequestBody StudentPreference studentPreference,
            @AuthenticationPrincipal StudentPrincipal student
    ) {
        return service.update(id, studentPreference, student.getId())
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(
            @PathVariable Integer id,
            @AuthenticationPrincipal StudentPrincipal student
    ) {
        return service.delete(id, student.getId())
                ? ResponseEntity.noContent().build()
                : ResponseEntity.notFound().build();
    }
}