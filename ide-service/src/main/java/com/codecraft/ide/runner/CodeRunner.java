package com.codecraft.ide.runner;

import com.codecraft.ide.dto.ExecutionResponse;

import java.util.List;

public interface CodeRunner {
    ExecutionResponse run(String sourceCode, List<String> inputs);
    String runnerName();
}
