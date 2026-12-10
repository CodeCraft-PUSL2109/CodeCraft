package com.codecraft.lesson.model;

import jakarta.persistence.*;

@Entity
@Table(name = "structure_rules")
public class StructureRule {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private RuleKind kind;

    @Column(length = 200, nullable = false)
    private String pattern;

    @Column(length = 200, nullable = false)
    private String message;

    public StructureRule() {}

    public StructureRule(RuleKind kind, String pattern, String message) {
        this.kind = kind;
        this.pattern = pattern;
        this.message = message;
    }

    public Long getId() { return id; }
    public RuleKind getKind() { return kind; }
    public void setKind(RuleKind kind) { this.kind = kind; }
    public String getPattern() { return pattern; }
    public void setPattern(String pattern) { this.pattern = pattern; }
    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }
}
