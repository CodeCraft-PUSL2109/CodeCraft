package com.codecraft.ide.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "ide")
public record IdeProperties(String runner, int maxConcurrentRuns, int queueTimeoutSeconds, Local local, Judge0 judge0) {

    public record Local(int timeLimitSeconds, int compileTimeoutSeconds, int memoryMb, int maxOutputChars,
                        String javaRelease) {
    }

    public record Judge0(String url, String apiKey, String rapidApiHost, int languageId, int timeLimitSeconds) {
    }
}
