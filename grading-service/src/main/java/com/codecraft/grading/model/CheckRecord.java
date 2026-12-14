package com.codecraft.grading.model;

import com.codecraft.grading.dto.CheckResult;
import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;

@Embeddable
public class CheckRecord {

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private CheckKind kind;

    @Column(nullable = false, length = 200)
    private String label;

    @Column(nullable = false)
    private boolean passed;

    @Column(nullable = false)
    private boolean hidden;

    @Column(name = "input_text", length = 2000)
    private String input;

    @Column(name = "expected_text", length = 2000)
    private String expected;

    @Column(name = "actual_text", length = 2000)
    private String actual;

    @Column(length = 500)
    private String message;

    protected CheckRecord() {
    }

    public static CheckRecord from(CheckResult check) {
        CheckRecord record = new CheckRecord();
        record.kind = check.kind();
        record.label = Texts.cut(check.label(), 200);
        record.passed = check.passed();
        record.hidden = check.hidden();
        record.input = Texts.cut(check.input(), 2000);
        record.expected = Texts.cut(check.expected(), 2000);
        record.actual = Texts.cut(check.actual(), 2000);
        record.message = Texts.cut(check.message(), 500);
        return record;
    }

    public CheckResult toResult() {
        return new CheckResult(kind, label, passed, hidden, input, expected, actual, message);
    }
}
