package com.codecraft.ide.dto;

public record RunnerInfo(String runner, String language, String javaVersion, int timeLimitSeconds, int maxInputs) {
}
