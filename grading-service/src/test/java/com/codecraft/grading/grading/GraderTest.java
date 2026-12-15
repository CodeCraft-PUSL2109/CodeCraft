package com.codecraft.grading.grading;

import com.codecraft.grading.client.IdeClient;
import com.codecraft.grading.dto.CheckResult;
import com.codecraft.grading.dto.remote.ExecutionResponse;
import com.codecraft.grading.dto.remote.ExecutionResponse.RunResult;
import com.codecraft.grading.dto.remote.GradingSpec;
import com.codecraft.grading.dto.remote.GradingSpec.OutputMatchMode;
import com.codecraft.grading.dto.remote.GradingSpec.RuleKind;
import com.codecraft.grading.dto.remote.GradingSpec.RuleSpec;
import com.codecraft.grading.dto.remote.GradingSpec.TestCaseSpec;
import com.codecraft.grading.model.CheckKind;
import com.codecraft.grading.model.Verdict;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GraderTest {

    private static final GradingSpec COUNT_DOWN = new GradingSpec(4L, "Count down", OutputMatchMode.EXACT,
            List.of(new TestCaseSpec("3", "3\n2\n1\nLift off!", false), new TestCaseSpec("1", "1\nLift off!", true)),
            List.of(new RuleSpec(RuleKind.REQUIRED, "\\b(for|while)\\s*\\(", "Use a loop (for or while)")));

    private final List<List<String>> ideCalls = new ArrayList<>();

    private IdeClient ideAnswering(boolean compiled, String... outputs) {
        return (code, inputs) -> {
            ideCalls.add(inputs);
            List<RunResult> runs = new ArrayList<>();
            for (int i = 0; i < outputs.length; i++) {
                runs.add(new RunResult(i, "OK", outputs[i], "", 0, 10, null));
            }
            return new ExecutionResponse("java", "local", compiled, compiled ? null : "Main.java:5: error: ';' expected", runs);
        };
    }

    private Grader grader(IdeClient ide) {
        return new Grader(List.of(new CodeStructureStrategy(), new OutputMatchStrategy()), ide);
    }

    @Test
    void aCorrectSolutionPassesEveryCheck() {
        GradeReport report = grader(ideAnswering(true, "3\n2\n1\nLift off!\n", "1\nLift off!\n"))
                .grade(COUNT_DOWN, "for (int i = n; i > 0; i--) { }");

        assertEquals(Verdict.PASSED, report.verdict());
        assertEquals(100, report.score());
        assertEquals(3, report.totalChecks());
        assertEquals(List.of("3", "1"), ideCalls.get(0));
        assertEquals("local", report.runner());
    }

    @Test
    void testsComeFirstThenStructureRules() {
        GradeReport report = grader(ideAnswering(true, "3\n2\n1\nLift off!", "1\nLift off!"))
                .grade(COUNT_DOWN, "System.out.println(\"3\\n2\\n1\\nLift off!\");");

        List<CheckKind> kinds = report.checks().stream().map(CheckResult::kind).toList();
        assertEquals(List.of(CheckKind.TEST, CheckKind.TEST, CheckKind.STRUCTURE), kinds);
        assertEquals(Verdict.FAILED, report.verdict());
        assertEquals(67, report.score());
    }

    @Test
    void aCompileErrorScoresZeroAndKeepsTheCompilerMessage() {
        GradeReport report = grader(ideAnswering(false)).grade(COUNT_DOWN, "for (int i = 0 i < 3; i++) { }");

        assertEquals(Verdict.COMPILE_ERROR, report.verdict());
        assertEquals(0, report.score());
        assertTrue(report.compileOutput().contains("';' expected"));
    }

    @Test
    void theCodeIsOnlyRunWhenAChosenStrategyNeedsIt() {
        GradingSpec rulesOnly = new GradingSpec(9L, "Rules only", OutputMatchMode.EXACT, List.of(),
                List.of(new RuleSpec(RuleKind.FORBIDDEN, "Math\\.", "Do not use Math")));

        GradeReport report = grader(ideAnswering(true)).grade(rulesOnly, "int x = Math.max(1, 2);");

        assertTrue(ideCalls.isEmpty());
        assertEquals(Verdict.FAILED, report.verdict());
        assertEquals("none", report.runner());
        assertNull(report.compileOutput());
    }
}
