package com.codecraft.grading.grading;

import com.codecraft.grading.dto.CheckResult;
import com.codecraft.grading.dto.remote.ExecutionResponse;
import com.codecraft.grading.dto.remote.ExecutionResponse.RunResult;
import com.codecraft.grading.dto.remote.GradingSpec;
import com.codecraft.grading.dto.remote.GradingSpec.TestCaseSpec;
import com.codecraft.grading.grading.compare.OutputComparator;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Component
public class OutputMatchStrategy implements GradingStrategy {

    @Override
    public String name() {
        return "output-match";
    }

    @Override
    public boolean appliesTo(GradingSpec spec) {
        return !spec.testCasesOrEmpty().isEmpty();
    }

    @Override
    public boolean needsExecution() {
        return true;
    }

    @Override
    public List<CheckResult> evaluate(GradingContext context) {
        OutputComparator comparator = OutputComparator.forMode(context.spec().outputMatch());
        ExecutionResponse execution = context.execution();
        List<TestCaseSpec> tests = context.spec().testCasesOrEmpty();
        List<CheckResult> checks = new ArrayList<>();
        int visibleNumber = 0;
        int hiddenNumber = 0;
        for (int i = 0; i < tests.size(); i++) {
            TestCaseSpec test = tests.get(i);
            String label = test.hidden() ? "Hidden test " + (++hiddenNumber) : "Test " + (++visibleNumber);
            checks.add(check(label, test, runFor(execution, i), execution != null && execution.compiled(), comparator));
        }
        return checks;
    }

    private static RunResult runFor(ExecutionResponse execution, int index) {
        if (execution == null || execution.runs() == null || index >= execution.runs().size()) {
            return null;
        }
        return execution.runs().get(index);
    }

    private static CheckResult check(String label, TestCaseSpec test, RunResult run, boolean compiled,
                                     OutputComparator comparator) {
        if (!compiled) {
            return result(label, test, false, null, "Not run: your code did not compile.", null);
        }
        if (run == null) {
            return result(label, test, false, null, "This test was not run.", null);
        }
        String status = run.status() == null ? "" : run.status();
        switch (status) {
            case "OK": {
                boolean same = comparator.matches(test.expectedOutput(), run.stdout());
                return result(label, test, same, run.stdout(), same ? null : "Wrong output.", null);
            }
            case "TIME_LIMIT_EXCEEDED":
                return result(label, test, false, run.stdout(), "Time limit exceeded: is there a loop that never ends?", null);
            case "OUTPUT_LIMIT_EXCEEDED":
                return result(label, test, false, null, "Your program printed far too much, so it was stopped.", null);
            case "RUNTIME_ERROR":
                return result(label, test, false, run.stdout(), "Runtime error.",
                        "Runtime error: " + RuntimeErrors.summarise(run.stderr()));
            default:
                return result(label, test, false, null, "This test was not run.", null);
        }
    }

    private static CheckResult result(String label, TestCaseSpec test, boolean passed, String actual, String shortMessage,
                                      String detailedMessage) {
        if (test.hidden()) {
            return CheckResult.hiddenTest(label, passed, shortMessage);
        }
        return CheckResult.visibleTest(label, passed, test.input(), test.expectedOutput(), actual,
                detailedMessage != null ? detailedMessage : shortMessage);
    }
}
