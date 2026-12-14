package com.codecraft.grading.dto;

import com.codecraft.grading.model.CheckRecord;
import com.codecraft.grading.model.Submission;
import com.codecraft.grading.model.Verdict;

import java.time.Instant;
import java.util.List;

public record SubmissionResult(
        Long id,
        String studentId,
        Long lessonId,
        String lessonTitle,
        Verdict verdict,
        int score,
        int passedChecks,
        int totalChecks,
        String compileOutput,
        String runner,
        List<CheckResult> checks,
        String sourceCode,
        Instant submittedAt) {

    public static SubmissionResult from(Submission submission) {
        List<CheckResult> checks = submission.getChecks().stream().map(CheckRecord::toResult).toList();
        return from(submission, checks);
    }

    public static SubmissionResult from(Submission submission, List<CheckResult> checks) {
        return new SubmissionResult(submission.getId(), submission.getStudentId(), submission.getLessonId(),
                submission.getLessonTitle(), submission.getVerdict(), submission.getScore(), submission.getPassedChecks(),
                submission.getTotalChecks(), submission.getCompileOutput(), submission.getRunner(), checks,
                submission.getSourceCode(), submission.getCreatedAt());
    }
}
