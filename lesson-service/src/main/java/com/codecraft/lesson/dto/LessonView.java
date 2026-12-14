package com.codecraft.lesson.dto;

import com.codecraft.lesson.model.Difficulty;
import com.codecraft.lesson.model.Lesson;
import com.codecraft.lesson.model.OutputMatchMode;
import com.codecraft.lesson.model.StructureRule;
import com.codecraft.lesson.model.TestCase;

import java.util.List;

public record LessonView(
        Long id,
        String title,
        String topic,
        Difficulty difficulty,
        String theory,
        String starterCode,
        OutputMatchMode outputMatch,
        List<Example> examples,
        int hiddenTestCount,
        List<String> requirements) {

    public record Example(String input, String expectedOutput) {
    }

    public static LessonView from(Lesson lesson) {
        List<Example> examples = lesson.getTestCases().stream()
                .filter(test -> !test.isHidden())
                .map(test -> new Example(test.getInput(), test.getExpectedOutput()))
                .toList();
        int hidden = (int) lesson.getTestCases().stream().filter(TestCase::isHidden).count();
        List<String> requirements = lesson.getStructureRules().stream()
                .map(StructureRule::getMessage)
                .toList();
        return new LessonView(lesson.getId(), lesson.getTitle(), lesson.getTopic(), lesson.getDifficulty(),
                lesson.getTheory(), lesson.getStarterCode(), lesson.getOutputMatch(), examples, hidden, requirements);
    }
}
