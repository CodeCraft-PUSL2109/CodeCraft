package com.codecraft.ide.runner;

import com.codecraft.ide.dto.RunResult;

import java.util.List;
import java.util.stream.IntStream;

public record ExecutionOutcome(boolean compiled, String compileOutput, List<RunResult> runs) {

    public static ExecutionOutcome compiled(List<RunResult> runs) {
        return new ExecutionOutcome(true, null, List.copyOf(runs));
    }

    public static ExecutionOutcome notCompiled(String compileOutput, int inputCount) {
        List<RunResult> skipped = IntStream.range(0, inputCount).mapToObj(RunResult::notRun).toList();
        String output = compileOutput == null || compileOutput.isBlank() ? "The code did not compile." : compileOutput.strip();
        return new ExecutionOutcome(false, output, skipped);
    }
}
