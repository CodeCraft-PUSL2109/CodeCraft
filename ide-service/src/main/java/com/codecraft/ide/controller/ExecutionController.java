package com.codecraft.ide.controller;

import com.codecraft.ide.dto.RunnerInfo;
import io.swagger.v3.oas.annotations.Operation;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class ExecutionController {
    @GetMapping("/ide/info")
    @Operation(summary = "Get runner capabilities and limits")
    public RunnerInfo runnerInfo(){
        String javaVersion = System.getProperty("java.version");
        return new RunnerInfo("local", "java", javaVersion, 5, 20);
    }
}
