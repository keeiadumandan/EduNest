package com.csit321g4.triplek.eduNest.controller;

import com.csit321g4.triplek.eduNest.dto.DormDetailsResponse;
import com.csit321g4.triplek.eduNest.security.StudentPrincipal;
import com.csit321g4.triplek.eduNest.service.SavedDormService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/saved-dorms")
@PreAuthorize("hasRole('STUDENT')")
public class SavedDormController {

    private final SavedDormService savedDormService;

    public SavedDormController(SavedDormService savedDormService) {
        this.savedDormService = savedDormService;
    }

    @GetMapping
    public List<DormDetailsResponse> getSavedDorms(@AuthenticationPrincipal StudentPrincipal student) {
        return savedDormService.getSavedDorms(student.getId());
    }

    @PutMapping("/{dormId}")
    public DormDetailsResponse saveDorm(
            @AuthenticationPrincipal StudentPrincipal student,
            @PathVariable Integer dormId
    ) {
        return savedDormService.save(student.getId(), dormId);
    }

    @DeleteMapping("/{dormId}")
    public ResponseEntity<Void> removeDorm(
            @AuthenticationPrincipal StudentPrincipal student,
            @PathVariable Integer dormId
    ) {
        savedDormService.remove(student.getId(), dormId);
        return ResponseEntity.noContent().build();
    }
}
