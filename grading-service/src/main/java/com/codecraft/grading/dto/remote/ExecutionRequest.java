package com.codecraft.grading.dto.remote;

import java.util.List;

public record ExecutionRequest(String language, String sourceCode, List<String> inputs) {
}
