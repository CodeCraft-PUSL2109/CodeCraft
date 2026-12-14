package com.codecraft.leaderboard;

import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record SnapshotRequest(

        @Size(max = 60, message = "Label must not exceed 60 characters")
        String label,

        @Pattern(
                regexp = "(?i)score|solved|accuracy",
                message = "Invalid sort option"
        )
        String sort

) {
}