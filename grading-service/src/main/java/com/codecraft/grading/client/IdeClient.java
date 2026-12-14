package com.codecraft.grading.client;

import com.codecraft.grading.dto.remote.ExecutionResponse;

import java.util.List;

@FunctionalInterface
public interface IdeClient {

    ExecutionResponse execute(String sourceCode, List<String> inputs);
}
