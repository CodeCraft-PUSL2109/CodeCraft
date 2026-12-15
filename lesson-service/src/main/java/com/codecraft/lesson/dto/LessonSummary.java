package com.codecraft.lesson.dto;

import com.codecraft.lesson.model.Difficulty;
import com.codecraft.lesson.model.Lesson;

public record LessonSummary(Long id, String title, String topic, Difficulty difficulty) {

    public static LessonSummary from(Lesson lesson) {
        return new LessonSummary(lesson.getId(), lesson.getTitle(), lesson.getTopic(), lesson.getDifficulty());
    }
}
