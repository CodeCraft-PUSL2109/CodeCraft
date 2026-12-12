package com.codecraft.ide.dto;

public record RunResult(int index, RunStatus status, String stdout, String stderr, Integer exitCode, long timeMs, String message) { }