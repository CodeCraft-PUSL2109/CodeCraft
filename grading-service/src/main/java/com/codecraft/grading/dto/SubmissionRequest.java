package com.codecraft.grading.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record SubmissionRequest(
        @NotBlank(message = "Enter your student ID first")
        @Pattern(regexp = "[A-Za-z0-9._@-]{2,40}", message = "Student ID: 2 to 40 letters, digits or . _ @ -")
        String studentId,

        @NotNull(message = "lessonId is required")
        @Min(value = 1, message = "lessonId must be a positive number")
        Long lessonId,

        @NotBlank(message = "Write some code first")
        @Size(max = 50000, message = "Code can be at most 50000 characters")
        String sourceCode) {
}
