package com.codecraft.grading.grading;

import com.codecraft.grading.dto.remote.ExecutionResponse;
import com.codecraft.grading.dto.remote.GradingSpec;

public record GradingContext(GradingSpec spec, String sourceCode, ExecutionResponse execution) {
}
