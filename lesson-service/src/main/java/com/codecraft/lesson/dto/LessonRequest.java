package com.codecraft.lesson.dto;

import com.codecraft.lesson.model.Difficulty;
import com.codecraft.lesson.model.OutputMatchMode;
import com.codecraft.lesson.model.RuleKind;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.util.List;

public record LessonRequest(
        @NotBlank(message = "Title is required")
        @Size(max = 120, message = "Title must be at most 120 characters")
        String title,

        @NotBlank(message = "Topic is required")
        @Size(max = 40, message = "Topic must be at most 40 characters")
        String topic,

        @NotNull(message = "Difficulty is required")
        Difficulty difficulty,

        @NotBlank(message = "Theory is required")
        @Size(max = 20000, message = "Theory must be at most 20000 characters")
        String theory,

        @NotBlank(message = "Starter code is required")
        @Size(max = 20000, message = "Starter code must be at most 20000 characters")
        String starterCode,

        @NotNull(message = "Output match mode is required")
        OutputMatchMode outputMatch,

        @NotNull(message = "Test cases are required")
        @Size(min = 1, max = 20, message = "Must provide between 1 and 20 test cases")
        @Valid
        List<TestCaseDto> testCases,

        @Size(max = 10, message = "At most 10 structure rules allowed")
        @Valid
        List<StructureRuleDto> structureRules
) {
    public record TestCaseDto(
            @Size(max = 10000, message = "Input must be at most 10000 characters")
            String input,

            @NotBlank(message = "Expected output is required")
            @Size(max = 10000, message = "Expected output must be at most 10000 characters")
            String expectedOutput,

            boolean hidden
    ) {}

    public record StructureRuleDto(
            @NotNull(message = "Rule kind is required")
            RuleKind kind,

            @NotBlank(message = "Pattern is required")
            @Size(min = 1, max = 200, message = "Pattern must be 1 to 200 characters")
            String pattern,

            @NotBlank(message = "Message is required")
            @Size(min = 1, max = 200, message = "Message must be 1 to 200 characters")
            String message
    ) {}
}