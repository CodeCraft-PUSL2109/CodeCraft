package com.codecraft.lesson.dto;

import com.codecraft.lesson.model.Difficulty;

public record LessonSummary(Long id, String title, String topic, Difficulty difficulty) {}