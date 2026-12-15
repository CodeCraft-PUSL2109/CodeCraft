package com.codecraft.lesson.controller;

import com.codecraft.lesson.dto.GradingSpec;
import com.codecraft.lesson.service.LessonService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/internal/lessons")
@Tag(name = "Internal", description = "Called by grading-service, not by browsers")
public class InternalLessonController {

    private final LessonService service;

    public InternalLessonController(LessonService service) {
        this.service = service;
    }

    @GetMapping("/{id}/grading")
    @Operation(summary = "Everything needed to grade a submission: all tests (hidden too) and all structure rules")
    public GradingSpec gradingSpec(@PathVariable("id") Long id) {
        return service.getGradingSpec(id);
    }
}
