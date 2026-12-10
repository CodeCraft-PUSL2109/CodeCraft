package com.codecraft.lesson.model;

import jakarta.persistence.*;

@Entity
@Table(name = "test_cases")
public class TestCase {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(length = 10000, nullable = false)
    private String input;

    @Column(length = 10000, nullable = false)
    private String expectedOutput;

    @Column(nullable = false)
    private boolean hidden;

    public TestCase() {}

    public TestCase(String input, String expectedOutput, boolean hidden) {
        this.input = input == null ? "" : input;
        this.expectedOutput = expectedOutput;
        this.hidden = hidden;
    }

    public Long getId() { return id; }
    public String getInput() { return input; }
    public void setInput(String input) { this.input = input == null ? "" : input; }
    public String getExpectedOutput() { return expectedOutput; }
    public void setExpectedOutput(String expectedOutput) { this.expectedOutput = expectedOutput; }
    public boolean isHidden() { return hidden; }
    public void setHidden(boolean hidden) { this.hidden = hidden; }
}