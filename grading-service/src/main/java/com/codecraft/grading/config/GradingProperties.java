package com.codecraft.grading.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "grading")
public record GradingProperties(int ideTimeoutSeconds) {
}
