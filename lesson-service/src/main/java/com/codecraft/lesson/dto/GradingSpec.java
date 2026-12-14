package com.codecraft.lesson.dto;

import com.codecraft.lesson.model.Lesson;
import com.codecraft.lesson.model.OutputMatchMode;
import com.codecraft.lesson.model.RuleKind;

import java.util.List;

public record GradingSpec(
        Long lessonId,
        String title,
        OutputMatchMode outputMatch,
        List<TestCaseSpec> testCases,
        List<RuleSpec> structureRules) {

    public record TestCaseSpec(String input, String expectedOutput, boolean hidden) {
    }

    public record RuleSpec(RuleKind kind, String pattern, String message) {
    }

    public static GradingSpec from(Lesson lesson) {
        List<TestCaseSpec> tests = lesson.getTestCases().stream()
                .map(test -> new TestCaseSpec(test.getInput(), test.getExpectedOutput(), test.isHidden()))
                .toList();
        List<RuleSpec> rules = lesson.getStructureRules().stream()
                .map(rule -> new RuleSpec(rule.getKind(), rule.getPattern(), rule.getMessage()))
                .toList();
        return new GradingSpec(lesson.getId(), lesson.getTitle(), lesson.getOutputMatch(), tests, rules);
    }
}
