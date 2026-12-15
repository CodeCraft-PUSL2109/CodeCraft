package com.codecraft.lesson.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "test_cases")
public class TestCase extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "lesson_id", nullable = false)
    private Lesson lesson;

    @Column(name = "input_text", nullable = false, length = 10000)
    private String input;

    @Column(name = "expected_output", nullable = false, length = 10000)
    private String expectedOutput;

    @Column(nullable = false)
    private boolean hidden;

    protected TestCase() {
    }

    public TestCase(String input, String expectedOutput, boolean hidden) {
        this.input = input == null ? "" : input;
        this.expectedOutput = expectedOutput;
        this.hidden = hidden;
    }

    void attachTo(Lesson lesson) {
        this.lesson = lesson;
    }

    public String getInput() {
        return input;
    }

    public String getExpectedOutput() {
        return expectedOutput;
    }

    public boolean isHidden() {
        return hidden;
    }
}
