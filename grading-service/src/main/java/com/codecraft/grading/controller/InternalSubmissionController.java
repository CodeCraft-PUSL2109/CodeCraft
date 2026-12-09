package com.codecraft.gradingservice.controller;

import com.codecraft.gradingservice.dto.SubmissionResponse;
import com.codecraft.gradingservice.service.SubmissionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/internal/submissions")
@Tag(name = "Internal Submissions", description = "Service-to-service submission lookup endpoints")
public class InternalSubmissionController {

    private final SubmissionService submissionService;

    public InternalSubmissionController(SubmissionService submissionService) {
        this.submissionService = submissionService;
    }

    @GetMapping("/{id}")
    @Operation(summary = "Internal: Get submission by ID", description = "Retrieves full submission details for internal services.")
    @ApiResponse(responseCode = "200", description = "Submission found")
    @ApiResponse(responseCode = "404", description = "Submission not found")
    public SubmissionResponse getInternalById(@PathVariable Long id) {
        return submissionService.getByIdInternal(id);
    }

    @GetMapping("/student/{studentId}")
    @Operation(summary = "Internal: Get submissions by student", description = "Retrieves all submissions for a given student ID.")
    @ApiResponse(responseCode = "200", description = "Submissions retrieved")
    public List<SubmissionResponse> getInternalByStudent(@PathVariable Long studentId) {
        return submissionService.getByStudentInternal(studentId);
    }

    @GetMapping("/lesson/{lessonId}")
    @Operation(summary = "Internal: Get submissions by lesson", description = "Retrieves all submissions for a given lesson ID.")
    @ApiResponse(responseCode = "200", description = "Submissions retrieved")
    public List<SubmissionResponse> getInternalByLesson(@PathVariable Long lessonId) {
        return submissionService.getByLessonInternal(lessonId);
    }
}
