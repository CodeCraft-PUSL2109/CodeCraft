package com.codecraft.grading.grading;

import com.codecraft.grading.client.IdeClient;
import com.codecraft.grading.dto.CheckResult;
import com.codecraft.grading.dto.remote.ExecutionResponse;
import com.codecraft.grading.dto.remote.GradingSpec;
import com.codecraft.grading.exception.BadRequestException;
import com.codecraft.grading.model.Verdict;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

@Component
public class Grader {

    private final List<GradingStrategy> strategies;
    private final IdeClient ide;

    public Grader(List<GradingStrategy> strategies, IdeClient ide) {
        this.strategies = List.copyOf(strategies);
        this.ide = ide;
    }

    public GradeReport grade(GradingSpec spec, String sourceCode) {
        List<GradingStrategy> chosen = strategies.stream().filter(strategy -> strategy.appliesTo(spec)).toList();
        if (chosen.isEmpty()) {
            throw new BadRequestException("Lesson " + spec.lessonId() + " has no tests or rules to grade with.");
        }

        ExecutionResponse execution = null;
        if (chosen.stream().anyMatch(GradingStrategy::needsExecution)) {
            List<String> inputs = spec.testCasesOrEmpty().stream()
                    .map(test -> test.input() == null ? "" : test.input())
                    .toList();
            execution = ide.execute(sourceCode, inputs);
        }

        GradingContext context = new GradingContext(spec, sourceCode, execution);
        List<CheckResult> checks = new ArrayList<>();
        for (GradingStrategy strategy : chosen) {
            checks.addAll(strategy.evaluate(context));
        }
        // Tests first, then structure rules, whatever order Spring found the strategies in (the sort is stable).
        checks.sort(Comparator.comparing(CheckResult::kind));

        int passed = (int) checks.stream().filter(CheckResult::passed).count();
        int total = checks.size();
        boolean compiled = execution == null || execution.compiled();
        Verdict verdict = !compiled ? Verdict.COMPILE_ERROR : (passed == total ? Verdict.PASSED : Verdict.FAILED);
        int score = !compiled || total == 0 ? 0 : (int) Math.round(100.0 * passed / total);
        String runner = execution == null ? "none" : execution.runner();
        return new GradeReport(verdict, score, passed, total, List.copyOf(checks),
                compiled ? null : execution.compileOutput(), runner);
    }
}
