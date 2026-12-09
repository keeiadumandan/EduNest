package com.csit321g4.triplek.eduNest.controller;

import com.csit321g4.triplek.eduNest.dto.AuthResponse;
import com.csit321g4.triplek.eduNest.dto.UserResponse;
import com.csit321g4.triplek.eduNest.entity.Student;
import com.csit321g4.triplek.eduNest.security.StudentPrincipal;
import com.csit321g4.triplek.eduNest.service.JwtService;
import com.csit321g4.triplek.eduNest.service.StudentService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/students")
@CrossOrigin(origins = "http://localhost:5173")
public class StudentController {

    private final StudentService service;
    private final JwtService jwtService;

    public StudentController(StudentService service, JwtService jwtService) {
        this.service = service;
        this.jwtService = jwtService;
    }

    @GetMapping
    public List<Student> getAll() {
        return service.getAll();
    }

    @GetMapping("/{id}")
    public ResponseEntity<Student> getById(
            @PathVariable Integer id,
            @AuthenticationPrincipal StudentPrincipal currentUser
    ) {
        if (!currentUser.getId().equals(id)) {
            return ResponseEntity.notFound().build();
        }
        return service.getById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PutMapping("/{id}")
    public ResponseEntity<AuthResponse> update(
            @RequestBody Student student,
            @AuthenticationPrincipal StudentPrincipal currentUser
    ) {
        return service.update(currentUser.getId(), student)
                .map(this::createAuthResponse)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @DeleteMapping("/me")
    public ResponseEntity<Void> deleteAccount(@AuthenticationPrincipal StudentPrincipal currentUser) {
        return service.deleteAccount(currentUser.getId())
                ? ResponseEntity.noContent().build()
                : ResponseEntity.notFound().build();
    }

    private AuthResponse createAuthResponse(Student student) {
        UserResponse user = new UserResponse(
                student.getStudentId(),
                student.getFirstName(),
                student.getLastName(),
                student.getEmail(),
                student.getRole()
        );
        return new AuthResponse(
                jwtService.generateToken(student.getEmail(), student.getStudentId()),
                "Bearer",
                user
        );
    }
}