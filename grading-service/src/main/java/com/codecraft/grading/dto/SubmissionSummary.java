package com.codecraft.grading.dto;

import com.codecraft.grading.model.Submission;
import com.codecraft.grading.model.Verdict;

import java.time.Instant;

public record SubmissionSummary(Long id, Long lessonId, String lessonTitle, Verdict verdict, int score,
                                Instant submittedAt) {

    public static SubmissionSummary from(Submission submission) {
        return new SubmissionSummary(submission.getId(), submission.getLessonId(), submission.getLessonTitle(),
                submission.getVerdict(), submission.getScore(), submission.getCreatedAt());
    }
}
