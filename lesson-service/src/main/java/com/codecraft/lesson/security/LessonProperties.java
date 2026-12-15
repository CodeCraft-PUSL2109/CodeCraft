package com.codecraft.lesson.security;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "lesson")
public record LessonProperties(String tutorKey) {
}
