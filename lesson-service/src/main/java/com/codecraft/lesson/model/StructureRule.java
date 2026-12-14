package com.codecraft.lesson.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "structure_rules")
public class StructureRule extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "lesson_id", nullable = false)
    private Lesson lesson;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private RuleKind kind;

    @Column(nullable = false, length = 200)
    private String pattern;

    @Column(nullable = false, length = 200)
    private String message;

    protected StructureRule() {
    }

    public StructureRule(RuleKind kind, String pattern, String message) {
        this.kind = kind;
        this.pattern = pattern;
        this.message = message;
    }

    void attachTo(Lesson lesson) {
        this.lesson = lesson;
    }

    public RuleKind getKind() {
        return kind;
    }

    public String getPattern() {
        return pattern;
    }

    public String getMessage() {
        return message;
    }
}
