package com.codecraft.grading.grading;

import com.codecraft.grading.dto.CheckResult;
import com.codecraft.grading.model.Verdict;

import java.util.List;

public record GradeReport(Verdict verdict, int score, int passedChecks, int totalChecks, List<CheckResult> checks,
                          String compileOutput, String runner) {
}
