package com.codecraft.ide.dto;

public record RunResult(int index, RunStatus status, String stdout, String stderr, Integer exitCode, long timeMs,
                        String message) {

    public static RunResult notRun(int index) {
        return new RunResult(index, RunStatus.NOT_RUN, "", "", null, 0, "Not run: the code did not compile.");
    }
}
