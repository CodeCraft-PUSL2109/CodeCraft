package com.codecraft.ide.runner;

import com.codecraft.ide.dto.ExecutionResponse;

import java.util.List;

public class LocalJavaRunner implements CodeRunner{
    @Override
    public ExecutionResponse run(String sourceCode, List<String> inputs) {
        return null;
    }

    @Override
    public String runnerName() {
        return "local";
    }
}