package com.codecraft.lesson.model;

import jakarta.persistence.*;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "lessons")
public class Lesson extends BaseEntity {

    @Column(length = 120, nullable = false)
    private String title;

    @Column(length = 40, nullable = false)
    private String topic;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Difficulty difficulty;

    @Column(length = 20000, nullable = false)
    private String theory;

    @Column(length = 20000, nullable = false)
    private String starterCode;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private OutputMatchMode outputMatch;

    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    @JoinColumn(name = "lesson_id", nullable = false)
    @OrderColumn(name = "case_order")
    private List<TestCase> testCases = new ArrayList<>();

    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    @JoinColumn(name = "lesson_id", nullable = false)
    @OrderColumn(name = "rule_order")
    private List<StructureRule> structureRules = new ArrayList<>();

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getTopic() { return topic; }
    public void setTopic(String topic) { this.topic = topic; }
    public Difficulty getDifficulty() { return difficulty; }
    public void setDifficulty(Difficulty difficulty) { this.difficulty = difficulty; }
    public String getTheory() { return theory; }
    public void setTheory(String theory) { this.theory = theory; }
    public String getStarterCode() { return starterCode; }
    public void setStarterCode(String starterCode) { this.starterCode = starterCode; }
    public OutputMatchMode getOutputMatch() { return outputMatch; }
    public void setOutputMatch(OutputMatchMode outputMatch) { this.outputMatch = outputMatch; }
    public List<TestCase> getTestCases() { return testCases; }
    public void setTestCases(List<TestCase> testCases) {
        this.testCases.clear();
        if (testCases != null) this.testCases.addAll(testCases);
    }
    public List<StructureRule> getStructureRules() { return structureRules; }
    public void setStructureRules(List<StructureRule> structureRules) {
        this.structureRules.clear();
        if (structureRules != null) this.structureRules.addAll(structureRules);
    }
}