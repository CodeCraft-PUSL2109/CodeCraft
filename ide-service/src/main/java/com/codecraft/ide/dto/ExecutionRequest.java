package com.codecraft.ide.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.List;

public record ExecutionRequest(
        @Pattern(regexp = "(?i)java", message = "Only Java is supported")
        String language,

        @NotBlank(message = "Source code is required")
        @Size(max = 50000, message = "Source code can be at most 50000 characters")
        String sourceCode,

        @Size(max = 20, message = "At most 20 inputs per request")
        List<String> inputs) {
}
