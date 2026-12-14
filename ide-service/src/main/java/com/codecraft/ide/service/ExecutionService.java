package com.codecraft.ide.service;

import com.codecraft.ide.config.IdeProperties;
import com.codecraft.ide.dto.ExecutionRequest;
import com.codecraft.ide.dto.ExecutionResponse;
import com.codecraft.ide.dto.RunnerInfo;
import com.codecraft.ide.exception.BadRequestException;
import com.codecraft.ide.exception.ServiceUnavailableException;
import com.codecraft.ide.runner.CodeRunner;
import com.codecraft.ide.runner.ExecutionOutcome;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;

@Service
public class ExecutionService {

    static final int MAX_INPUT_CHARS = 10_000;
    static final int MAX_INPUTS = 20;

    private final CodeRunner runner;
    private final IdeProperties properties;
    private final Semaphore slots;

    public ExecutionService(CodeRunner runner, IdeProperties properties) {
        this.runner = runner;
        this.properties = properties;
        this.slots = new Semaphore(Math.max(1, properties.maxConcurrentRuns()), true);
    }

    public ExecutionResponse execute(ExecutionRequest request) {
        List<String> inputs = normalise(request.inputs());
        waitForASlot();
        try {
            ExecutionOutcome outcome = runner.execute(request.sourceCode(), inputs);
            return new ExecutionResponse("java", runner.name(), outcome.compiled(), outcome.compileOutput(), outcome.runs());
        } finally {
            slots.release();
        }
    }

    public RunnerInfo info() {
        int timeLimit = "judge0".equals(runner.name())
                ? properties.judge0().timeLimitSeconds()
                : properties.local().timeLimitSeconds();
        return new RunnerInfo(runner.name(), "java", runner.javaVersion(), timeLimit, MAX_INPUTS);
    }

    static List<String> normalise(List<String> inputs) {
        if (inputs == null || inputs.isEmpty()) {
            return List.of("");
        }
        List<String> result = new ArrayList<>();
        for (int i = 0; i < inputs.size(); i++) {
            String input = inputs.get(i) == null ? "" : inputs.get(i);
            if (input.length() > MAX_INPUT_CHARS) {
                throw new BadRequestException("Input " + (i + 1) + " is longer than " + MAX_INPUT_CHARS + " characters.");
            }
            result.add(input);
        }
        return result;
    }

    private void waitForASlot() {
        try {
            if (!slots.tryAcquire(properties.queueTimeoutSeconds(), TimeUnit.SECONDS)) {
                throw new ServiceUnavailableException("The code runner is busy. Please try again in a moment.");
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new ServiceUnavailableException("Interrupted while waiting for the code runner.");
        }
    }
}
