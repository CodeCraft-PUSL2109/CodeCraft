package com.codecraft.leaderboard;

import java.time.LocalDateTime;

public record SnapshotSummary(
        Long id,
        String label,
        String sort,
        LocalDateTime createdAt,
        int totalStudents
) {
}