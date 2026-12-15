package com.codecraft.grading.client;

import com.codecraft.grading.dto.remote.GradingSpec;

@FunctionalInterface
public interface LessonClient {

    GradingSpec fetchGradingSpec(Long lessonId);
}
