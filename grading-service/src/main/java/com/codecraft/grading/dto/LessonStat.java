package com.codecraft.grading.dto;

public record LessonStat(Long lessonId, String lessonTitle, long attempts, long students, long studentsPassed,
                         int passRate) {
}
