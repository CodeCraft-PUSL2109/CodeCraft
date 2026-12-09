package com.codecraft.gradingservice.controller;

import com.codecraft.gradingservice.dto.CreateSubmissionRequest;
import com.codecraft.gradingservice.dto.SubmissionResponse;
import com.codecraft.gradingservice.service.SubmissionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/submissions")
@Tag(name = "Submissions", description = "Student code submission and history endpoints")
public class SubmissionController {

    private final SubmissionService submissionService;

    public SubmissionController(SubmissionService submissionService) {
        this.submissionService = submissionService;
    }

    @PostMapping
    @Operation(summary = "Submit code for grading", description = "Validates request, queries lesson-service and ide-service, runs grading, and persists result.")
    @ApiResponse(responseCode = "201", description = "Submission graded and saved")
    @ApiResponse(responseCode = "400", description = "Invalid submission payload")
    @ApiResponse(responseCode = "503", description = "Downstream lesson-service or ide-service unavailable")
    public ResponseEntity<SubmissionResponse> createSubmission(
            @RequestHeader("X-Student-Id") Long requesterStudentId,
            @Valid @RequestBody CreateSubmissionRequest request
    ) {
        SubmissionResponse created = submissionService.submit(requesterStudentId, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @GetMapping
    @Operation(summary = "List submission history", description = "Returns submissions for the requesting student (optionally filtered by lessonId).")
    @ApiResponse(responseCode = "200", description = "Submission history retrieved")
    public List<SubmissionResponse> getSubmissions(
            @RequestHeader("X-Student-Id") Long requesterStudentId,
            @RequestParam(required = false) Long lessonId
    ) {
        return submissionService.getHistory(requesterStudentId, lessonId);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get submission by ID", description = "Returns a single submission if owned by the requesting student.")
    @ApiResponse(responseCode = "200", description = "Submission found")
    @ApiResponse(responseCode = "403", description = "Student does not own this submission")
    @ApiResponse(responseCode = "404", description = "Submission not found")
    public SubmissionResponse getSubmissionById(
            @RequestHeader("X-Student-Id") Long requesterStudentId,
            @PathVariable Long id
    ) {
        return submissionService.getByIdForStudent(requesterStudentId, id);
    }
}