package com.codecraft.lesson.dto;

import com.codecraft.lesson.model.Difficulty;
import com.codecraft.lesson.model.OutputMatchMode;
import com.codecraft.lesson.model.RuleKind;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

public record LessonRequest(
        @NotBlank(message = "Title is required")
        @Size(max = 120, message = "Title can be at most 120 characters")
        String title,

        @NotBlank(message = "Topic is required")
        @Size(max = 40, message = "Topic can be at most 40 characters")
        String topic,

        @NotNull(message = "Difficulty is required (BEGINNER, INTERMEDIATE or ADVANCED)")
        Difficulty difficulty,

        @NotBlank(message = "Theory is required")
        @Size(max = 20000, message = "Theory can be at most 20000 characters")
        String theory,

        @NotBlank(message = "Starter code is required")
        @Size(max = 20000, message = "Starter code can be at most 20000 characters")
        String starterCode,

        @NotNull(message = "Output match is required (EXACT, IGNORE_CASE or IGNORE_WHITESPACE)")
        OutputMatchMode outputMatch,

        @NotNull(message = "Add at least one test case")
        @Size(min = 1, max = 20, message = "A lesson needs 1 to 20 test cases")
        List<@Valid TestCaseRequest> testCases,

        @Size(max = 10, message = "A lesson can have at most 10 structure rules")
        List<@Valid StructureRuleRequest> structureRules) {

    public record TestCaseRequest(
            @Size(max = 10000, message = "Input can be at most 10000 characters")
            String input,

            @NotNull(message = "Expected output is required")
            @Size(max = 10000, message = "Expected output can be at most 10000 characters")
            String expectedOutput,

            boolean hidden) {
    }

    public record StructureRuleRequest(
            @NotNull(message = "Rule kind is required (REQUIRED or FORBIDDEN)")
            RuleKind kind,

            @NotBlank(message = "Pattern is required")
            @Size(max = 200, message = "Pattern can be at most 200 characters")
            String pattern,

            @NotBlank(message = "Message is required")
            @Size(max = 200, message = "Message can be at most 200 characters")
            String message) {
    }
}
