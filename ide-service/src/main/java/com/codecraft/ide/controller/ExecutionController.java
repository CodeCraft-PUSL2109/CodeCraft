package com.codecraft.ide.controller;

import com.codecraft.ide.dto.ExecutionRequest;
import com.codecraft.ide.dto.ExecutionResponse;
import com.codecraft.ide.dto.RunnerInfo;
import com.codecraft.ide.service.ExecutionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/ide")
@Tag(name = "IDE", description = "Compile and run Java code")
public class ExecutionController {

    private final ExecutionService service;

    public ExecutionController(ExecutionService service) {
        this.service = service;
    }

    @PostMapping("/execute")
    @Operation(summary = "Compile the program once and run it with each input (at most 20). The class must be called Main.")
    public ExecutionResponse execute(@Valid @RequestBody ExecutionRequest request) {
        return service.execute(request);
    }

    @GetMapping("/info")
    @Operation(summary = "Which runner is used (local or judge0), the Java version and the time limit")
    public RunnerInfo info() {
        return service.info();
    }
}
