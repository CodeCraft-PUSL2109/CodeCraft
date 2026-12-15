package com.codecraft.lesson.dto;

import com.codecraft.lesson.model.Difficulty;
import com.codecraft.lesson.model.Lesson;
import com.codecraft.lesson.model.OutputMatchMode;
import com.codecraft.lesson.model.RuleKind;

import java.time.Instant;
import java.util.List;

public record LessonDetail(
        Long id,
        String title,
        String topic,
        Difficulty difficulty,
        String theory,
        String starterCode,
        OutputMatchMode outputMatch,
        List<TestCaseDto> testCases,
        List<StructureRuleDto> structureRules,
        Instant createdAt,
        Instant updatedAt) {

    public record TestCaseDto(String input, String expectedOutput, boolean hidden) {
    }

    public record StructureRuleDto(RuleKind kind, String pattern, String message) {
    }

    public static LessonDetail from(Lesson lesson) {
        List<TestCaseDto> tests = lesson.getTestCases().stream()
                .map(test -> new TestCaseDto(test.getInput(), test.getExpectedOutput(), test.isHidden()))
                .toList();
        List<StructureRuleDto> rules = lesson.getStructureRules().stream()
                .map(rule -> new StructureRuleDto(rule.getKind(), rule.getPattern(), rule.getMessage()))
                .toList();
        return new LessonDetail(lesson.getId(), lesson.getTitle(), lesson.getTopic(), lesson.getDifficulty(),
                lesson.getTheory(), lesson.getStarterCode(), lesson.getOutputMatch(), tests, rules,
                lesson.getCreatedAt(), lesson.getUpdatedAt());
    }
}
