package com.codecraft.ide.dto;

import java.util.List;

public record ExecutionRequest(String language, String sourceCode, List<String> inputs) { }