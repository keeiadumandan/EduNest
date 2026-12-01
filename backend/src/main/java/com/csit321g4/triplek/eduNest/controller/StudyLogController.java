package com.csit321g4.triplek.eduNest.controller;

import com.csit321g4.triplek.eduNest.dto.StudyLogRequest;
import com.csit321g4.triplek.eduNest.dto.StudyLogResponse;
import com.csit321g4.triplek.eduNest.security.StudentPrincipal;
import com.csit321g4.triplek.eduNest.service.StudyLogService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/study-logs")
@PreAuthorize("hasRole('STUDENT')")
public class StudyLogController {

    private final StudyLogService studyLogService;

    public StudyLogController(StudyLogService studyLogService) {
        this.studyLogService = studyLogService;
    }

    @PostMapping
    public StudyLogResponse create(
            @AuthenticationPrincipal StudentPrincipal student,
            @RequestBody StudyLogRequest request
    ) {
        return studyLogService.create(student.getId(), request);
    }

    @GetMapping
    public List<StudyLogResponse> getMyLogs(@AuthenticationPrincipal StudentPrincipal student) {
        return studyLogService.getByStudent(student.getId());
    }
}
