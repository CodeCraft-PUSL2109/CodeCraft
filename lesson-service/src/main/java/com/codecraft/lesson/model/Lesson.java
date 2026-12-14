package com.codecraft.lesson.model;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

@Entity
@Table(name = "lessons")
public class Lesson extends BaseEntity {

    @Column(nullable = false, length = 120)
    private String title;

    @Column(nullable = false, length = 40)
    private String topic;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Difficulty difficulty;

    @Column(nullable = false, length = 20000)
    private String theory;

    @Column(name = "starter_code", nullable = false, length = 20000)
    private String starterCode;

    @Enumerated(EnumType.STRING)
    @Column(name = "output_match", nullable = false, length = 20)
    private OutputMatchMode outputMatch;

    @OneToMany(mappedBy = "lesson", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id ASC")
    private List<TestCase> testCases = new ArrayList<>();

    @OneToMany(mappedBy = "lesson", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id ASC")
    private List<StructureRule> structureRules = new ArrayList<>();

    protected Lesson() {
    }

    public Lesson(String title, String topic, Difficulty difficulty, String theory, String starterCode,
                  OutputMatchMode outputMatch) {
        assign(title, topic, difficulty, theory, starterCode, outputMatch);
    }

    public void update(String title, String topic, Difficulty difficulty, String theory, String starterCode,
                       OutputMatchMode outputMatch) {
        assign(title, topic, difficulty, theory, starterCode, outputMatch);
    }

    private void assign(String title, String topic, Difficulty difficulty, String theory, String starterCode,
                        OutputMatchMode outputMatch) {
        this.title = title;
        this.topic = topic;
        this.difficulty = difficulty;
        this.theory = theory;
        this.starterCode = starterCode;
        this.outputMatch = outputMatch;
    }

    public void replaceTestCases(List<TestCase> newTests) {
        testCases.clear();
        for (TestCase test : newTests) {
            test.attachTo(this);
            testCases.add(test);
        }
    }

    public void replaceStructureRules(List<StructureRule> newRules) {
        structureRules.clear();
        for (StructureRule rule : newRules) {
            rule.attachTo(this);
            structureRules.add(rule);
        }
    }

    public List<TestCase> getTestCases() {
        return Collections.unmodifiableList(testCases);
    }

    public List<StructureRule> getStructureRules() {
        return Collections.unmodifiableList(structureRules);
    }

    public String getTitle() {
        return title;
    }

    public String getTopic() {
        return topic;
    }

    public Difficulty getDifficulty() {
        return difficulty;
    }

    public String getTheory() {
        return theory;
    }

    public String getStarterCode() {
        return starterCode;
    }

    public OutputMatchMode getOutputMatch() {
        return outputMatch;
    }
}
