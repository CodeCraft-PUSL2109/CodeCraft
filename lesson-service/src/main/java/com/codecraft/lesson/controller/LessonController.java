package com.codecraft.lesson.controller;

import com.codecraft.lesson.dto.LessonDetail;
import com.codecraft.lesson.dto.LessonRequest;
import com.codecraft.lesson.dto.LessonSummary;
import com.codecraft.lesson.dto.LessonView;
import com.codecraft.lesson.model.Difficulty;
import com.codecraft.lesson.security.TutorKeyCheck;
import com.codecraft.lesson.service.LessonService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/lessons")
@Tag(name = "Lessons", description = "CRUD, search and filtering of coding lessons")
public class LessonController {

    private final LessonService service;
    private final TutorKeyCheck tutorKeyCheck;

    public LessonController(LessonService service, TutorKeyCheck tutorKeyCheck) {
        this.service = service;
        this.tutorKeyCheck = tutorKeyCheck;
    }

    @GetMapping
    @Operation(summary = "List lessons; filter by topic, difficulty and/or a search text (title, topic, theory)")
    public List<LessonSummary> search(
            @RequestParam(name = "topic", required = false) String topic,
            @RequestParam(name = "difficulty", required = false) Difficulty difficulty,
            @RequestParam(name = "q", required = false) String q) {
        return service.search(topic, difficulty, q);
    }

    @GetMapping("/topics")
    @Operation(summary = "All topics that have at least one lesson (for the filter drop-down)")
    public List<String> topics() {
        return service.topics();
    }

    @GetMapping("/tutor-check")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "204 if the X-Tutor-Key header is right, 401 if not (the Tutor page uses it to check the key)")
    public void checkTutorKey(@RequestHeader(name = TutorKeyCheck.HEADER, required = false) String tutorKey) {
        tutorKeyCheck.require(tutorKey);
    }

    @GetMapping("/{id}")
    @Operation(summary = "One lesson as a student sees it (hidden tests are only counted)")
    public LessonView get(@PathVariable("id") Long id) {
        return service.getView(id);
    }

    @GetMapping("/{id}/full")
    @Operation(summary = "One lesson with ALL tests and rules, for editing (tutor key needed)")
    public LessonDetail getFull(
            @PathVariable("id") Long id,
            @RequestHeader(name = TutorKeyCheck.HEADER, required = false) String tutorKey) {
        tutorKeyCheck.require(tutorKey);
        return service.getDetail(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create a lesson (tutor key needed)")
    public LessonDetail create(
            @Valid @RequestBody LessonRequest request,
            @RequestHeader(name = TutorKeyCheck.HEADER, required = false) String tutorKey) {
        tutorKeyCheck.require(tutorKey);
        return service.create(request);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Replace a lesson, its tests and its rules (tutor key needed)")
    public LessonDetail update(
            @PathVariable("id") Long id,
            @Valid @RequestBody LessonRequest request,
            @RequestHeader(name = TutorKeyCheck.HEADER, required = false) String tutorKey) {
        tutorKeyCheck.require(tutorKey);
        return service.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Delete a lesson with its tests and rules (tutor key needed)")
    public void delete(
            @PathVariable("id") Long id,
            @RequestHeader(name = TutorKeyCheck.HEADER, required = false) String tutorKey) {
        tutorKeyCheck.require(tutorKey);
        service.delete(id);
    }
}
