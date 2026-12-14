package com.codecraft.leaderboard;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "snapshots.html")
public class Snapshot {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String label;
    private String sort;
    private LocalDateTime createdAt;
    private Long createdBy;
    private int totalStudents;

    @Lob
    private String entriesJson;

    public Snapshot() {
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getLabel() {
        return label;
    }

    public void setLabel(String label) {
        this.label = label;
    }

    public String getSort() {
        return sort;
    }

    public void setSort(String sort) {
        this.sort = sort;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public Long getCreatedBy() {
        return createdBy;
    }

    public void setCreatedBy(Long createdBy) {
        this.createdBy = createdBy;
    }

    public int getTotalStudents() {
        return totalStudents;
    }

    public void setTotalStudents(int totalStudents) {
        this.totalStudents = totalStudents;
    }

    public String getEntriesJson() {
        return entriesJson;
    }

    public void setEntriesJson(String entriesJson) {
        this.entriesJson = entriesJson;
    }
}
