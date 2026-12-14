package com.codecraft.lesson.dto;

import com.codecraft.lesson.model.Difficulty;
import com.codecraft.lesson.model.OutputMatchMode;
import java.util.List;

public record LessonView(
        Long id,
        String title,
        String topic,
        Difficulty difficulty,
        String theory,
        String starterCode,
        OutputMatchMode outputMatch,
        List<ExampleCase> examples,
        int hiddenTestCount,
        List<String> requirements
) {
    public record ExampleCase(String input, String expectedOutput) {}
}
