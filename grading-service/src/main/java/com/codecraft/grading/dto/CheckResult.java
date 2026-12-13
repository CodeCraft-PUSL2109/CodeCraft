package com.codecraft.grading.dto;

import com.codecraft.grading.model.CheckKind;

public record CheckResult(CheckKind kind, String label, boolean passed, boolean hidden, String input,
                          String expected, String actual, String message) {

    public static CheckResult visibleTest(String label, boolean passed, String input, String expected, String actual,
                                          String message) {
        return new CheckResult(CheckKind.TEST, label, passed, false, input, expected, actual, message);
    }

    public static CheckResult hiddenTest(String label, boolean passed, String message) {
        return new CheckResult(CheckKind.TEST, label, passed, true, null, null, null, message);
    }

    public static CheckResult structure(String label, boolean passed, String message) {
        return new CheckResult(CheckKind.STRUCTURE, label, passed, false, null, null, null, message);
    }
}
