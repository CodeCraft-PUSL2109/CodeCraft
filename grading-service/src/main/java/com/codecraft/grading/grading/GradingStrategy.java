package com.codecraft.grading.grading;

import com.codecraft.grading.dto.CheckResult;
import com.codecraft.grading.dto.remote.GradingSpec;

import java.util.List;

public interface GradingStrategy {

    String name();

    boolean appliesTo(GradingSpec spec);

    boolean needsExecution();

    List<CheckResult> evaluate(GradingContext context);
}
