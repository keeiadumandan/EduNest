package com.csit321g4.triplek.eduNest.controller;

import com.csit321g4.triplek.eduNest.entity.Review;
import com.csit321g4.triplek.eduNest.dto.ReviewResponse;
import com.csit321g4.triplek.eduNest.security.StudentPrincipal;
import com.csit321g4.triplek.eduNest.service.ReviewService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/reviews")
@CrossOrigin(origins = "http://localhost:5173")
public class ReviewController {

    private final ReviewService service;

    public ReviewController(ReviewService service) {
        this.service = service;
    }

    @PostMapping
    @PreAuthorize("hasRole('STUDENT')")
    public Review create(
            @RequestBody Review review,
            @AuthenticationPrincipal StudentPrincipal student
    ) {
        return service.create(review, student.getId());
    }

    @GetMapping
    @PreAuthorize("hasRole('STUDENT')")
    public List<ReviewResponse> getAll(@AuthenticationPrincipal StudentPrincipal student) {
        return service.getByStudentId(student.getId());
    }

    @GetMapping("/dorm/{dormId}")
    @PreAuthorize("hasAnyRole('STUDENT', 'OWNER')")
    public List<ReviewResponse> getByDorm(@PathVariable Integer dormId) {
        return service.getByDormId(dormId);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasRole('STUDENT')")
    public ResponseEntity<Review> getById(@PathVariable Integer id) {
        return service.getById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('STUDENT')")
    public ResponseEntity<Review> update(
            @PathVariable Integer id,
            @RequestBody Review review,
            @AuthenticationPrincipal StudentPrincipal student
    ) {
        return service.update(id, review, student.getId())
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('STUDENT')")
    public ResponseEntity<Void> delete(
            @PathVariable Integer id,
            @AuthenticationPrincipal StudentPrincipal student
    ) {
        return service.delete(id, student.getId())
                ? ResponseEntity.noContent().build()
                : ResponseEntity.notFound().build();
    }
}