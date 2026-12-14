package com.codecraft.leaderboard;

public record SnapshotEntry(
        int rank,
        Long userId,
        String displayName,
        int totalScore,
        int lessonsPassed
) {
}