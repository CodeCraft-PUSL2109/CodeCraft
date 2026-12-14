package com.codecraft.grading.controller;

import com.codecraft.grading.dto.LessonStat;
import com.codecraft.grading.dto.SubmissionRequest;
import com.codecraft.grading.dto.SubmissionResult;
import com.codecraft.grading.dto.SubmissionSummary;
import com.codecraft.grading.service.SubmissionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/submissions")
@Tag(name = "Submissions", description = "Submit code for grading, see history and class statistics")
public class SubmissionController {

    private final SubmissionService service;

    public SubmissionController(SubmissionService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Grade code against every test (hidden ones too) and every structure rule, then save it")
    public SubmissionResult submit(@Valid @RequestBody SubmissionRequest request) {
        return service.submit(request);
    }

    @GetMapping
    @Operation(summary = "A student's submissions, newest first; add lessonId to see one lesson only")
    public List<SubmissionSummary> history(
            @RequestParam(name = "studentId") String studentId,
            @RequestParam(name = "lessonId", required = false) Long lessonId) {
        return service.history(studentId, lessonId);
    }

    @GetMapping("/stats")
    @Operation(summary = "Class progress per lesson: attempts, students and pass rate (reporting)")
    public List<LessonStat> stats() {
        return service.stats();
    }

    @GetMapping("/{id}")
    @Operation(summary = "One submission with its code and every check")
    public SubmissionResult get(@PathVariable("id") Long id) {
        return service.get(id);
    }
}
