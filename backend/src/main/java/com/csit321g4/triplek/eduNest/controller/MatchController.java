package com.csit321g4.triplek.eduNest.controller;

import com.csit321g4.triplek.eduNest.dto.RankedDormResponse;
import com.csit321g4.triplek.eduNest.security.StudentPrincipal;
import com.csit321g4.triplek.eduNest.service.MatchService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/matches")
@PreAuthorize("hasRole('STUDENT')")
public class MatchController {

    private final MatchService service;

    public MatchController(MatchService service) {
        this.service = service;
    }

    @GetMapping("/my")
    public List<RankedDormResponse> getMyMatches(@AuthenticationPrincipal StudentPrincipal student) {
        return service.getRankedDorms(student.getId());
    }
}