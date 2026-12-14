package com.codecraft.grading.dto.remote;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public record GradingSpec(
        Long lessonId,
        String title,
        OutputMatchMode outputMatch,
        List<TestCaseSpec> testCases,
        List<RuleSpec> structureRules) {

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record TestCaseSpec(String input, String expectedOutput, boolean hidden) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record RuleSpec(RuleKind kind, String pattern, String message) {
    }

    public enum OutputMatchMode { EXACT, IGNORE_CASE, IGNORE_WHITESPACE }

    public enum RuleKind { REQUIRED, FORBIDDEN }

    public List<TestCaseSpec> testCasesOrEmpty() {
        return testCases == null ? List.of() : testCases;
    }

    public List<RuleSpec> structureRulesOrEmpty() {
        return structureRules == null ? List.of() : structureRules;
    }
}
