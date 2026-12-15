package com.codecraft.ide.dto;

import java.util.List;

public record ExecutionResponse(String language, String runner, boolean compiled, String compileOutput,
                                List<RunResult> runs) {
}
