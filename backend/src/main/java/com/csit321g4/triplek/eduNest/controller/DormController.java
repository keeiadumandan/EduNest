package com.csit321g4.triplek.eduNest.controller;

import com.csit321g4.triplek.eduNest.dto.DormProfileResponse;
import com.csit321g4.triplek.eduNest.entity.Dorm;
import com.csit321g4.triplek.eduNest.security.StudentPrincipal;
import com.csit321g4.triplek.eduNest.service.DormProfileService;
import com.csit321g4.triplek.eduNest.service.DormService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/dorms")
@CrossOrigin(origins = "http://localhost:5173")
public class DormController {

    private final DormService service;
    private final DormProfileService profileService;

    public DormController(DormService service, DormProfileService profileService) {
        this.service = service;
        this.profileService = profileService;
    }

    @GetMapping("/{id}/profile")
    public DormProfileResponse profile(@PathVariable Integer id) {
        return profileService.profile(id);
    }

    @PostMapping
    @PreAuthorize("hasRole('OWNER')")
    public Dorm create(@RequestBody Dorm dorm, @AuthenticationPrincipal StudentPrincipal owner) {
        return service.create(dorm, owner.getId());
    }

    @GetMapping
    public List<Dorm> getAll() {
        return service.getAll();
    }

    @GetMapping("/{id}")
    public ResponseEntity<Dorm> getById(@PathVariable Integer id) {
        return service.getById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('OWNER')")
    public ResponseEntity<Dorm> update(
            @PathVariable Integer id,
            @RequestBody Dorm dorm,
            @AuthenticationPrincipal StudentPrincipal owner
    ) {
        return service.update(id, dorm, owner.getId())
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('OWNER')")
    public ResponseEntity<Void> delete(@PathVariable Integer id, @AuthenticationPrincipal StudentPrincipal owner) {
        return service.delete(id, owner.getId())
                ? ResponseEntity.noContent().build()
                : ResponseEntity.notFound().build();
    }
}