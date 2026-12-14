package com.codecraft.grading.model;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

@Entity
@Table(name = "submissions")
public class Submission extends BaseEntity {

    @Column(name = "student_id", nullable = false, length = 40)
    private String studentId;

    @Column(name = "lesson_id", nullable = false)
    private Long lessonId;

    @Column(name = "lesson_title", nullable = false, length = 120)
    private String lessonTitle;

    @Column(name = "source_code", nullable = false, length = 50000)
    private String sourceCode;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Verdict verdict;

    @Column(nullable = false)
    private int score;

    @Column(name = "passed_checks", nullable = false)
    private int passedChecks;

    @Column(name = "total_checks", nullable = false)
    private int totalChecks;

    @Column(name = "compile_output", length = 10000)
    private String compileOutput;

    @Column(nullable = false, length = 20)
    private String runner;

    @ElementCollection
    @CollectionTable(name = "submission_checks", joinColumns = @JoinColumn(name = "submission_id"))
    @OrderColumn(name = "check_index")
    private List<CheckRecord> checks = new ArrayList<>();

    protected Submission() {
    }

    public Submission(String studentId, Long lessonId, String lessonTitle, String sourceCode, Verdict verdict,
                      int score, int passedChecks, int totalChecks, String compileOutput, String runner,
                      List<CheckRecord> checks) {
        this.studentId = studentId;
        this.lessonId = lessonId;
        this.lessonTitle = lessonTitle;
        this.sourceCode = sourceCode;
        this.verdict = verdict;
        this.score = score;
        this.passedChecks = passedChecks;
        this.totalChecks = totalChecks;
        this.compileOutput = compileOutput;
        this.runner = runner;
        this.checks.addAll(checks);
    }

    public String getStudentId() {
        return studentId;
    }

    public Long getLessonId() {
        return lessonId;
    }

    public String getLessonTitle() {
        return lessonTitle;
    }

    public String getSourceCode() {
        return sourceCode;
    }

    public Verdict getVerdict() {
        return verdict;
    }

    public int getScore() {
        return score;
    }

    public int getPassedChecks() {
        return passedChecks;
    }

    public int getTotalChecks() {
        return totalChecks;
    }

    public String getCompileOutput() {
        return compileOutput;
    }

    public String getRunner() {
        return runner;
    }

    public List<CheckRecord> getChecks() {
        return Collections.unmodifiableList(checks);
    }
}
