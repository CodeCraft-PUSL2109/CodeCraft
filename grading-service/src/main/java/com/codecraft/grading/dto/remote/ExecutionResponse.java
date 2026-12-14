package com.codecraft.grading.dto.remote;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public record ExecutionResponse(String language, String runner, boolean compiled, String compileOutput,
                                List<RunResult> runs) {

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record RunResult(int index, String status, String stdout, String stderr, Integer exitCode, long timeMs,
                            String message) {
    }
}
