package com.codecraft.grading.grading;

import com.codecraft.grading.dto.CheckResult;
import com.codecraft.grading.dto.remote.GradingSpec;
import com.codecraft.grading.dto.remote.GradingSpec.OutputMatchMode;
import com.codecraft.grading.dto.remote.GradingSpec.RuleKind;
import com.codecraft.grading.dto.remote.GradingSpec.RuleSpec;
import com.codecraft.grading.model.CheckKind;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CodeStructureStrategyTest {

    private static final RuleSpec USE_A_LOOP = new RuleSpec(RuleKind.REQUIRED, "\\b(for|while)\\s*\\(", "Use a loop");
    private static final RuleSpec NO_REVERSE = new RuleSpec(RuleKind.FORBIDDEN, "\\.reverse\\s*\\(", "Do not use reverse()");

    private final CodeStructureStrategy strategy = new CodeStructureStrategy();

    private List<CheckResult> evaluate(String code, RuleSpec... rules) {
        GradingSpec spec = new GradingSpec(1L, "Reverse", OutputMatchMode.EXACT, List.of(), List.of(rules));
        return strategy.evaluate(new GradingContext(spec, code, null));
    }

    @Test
    void requiredAndForbiddenPatternsAreChecked() {
        List<CheckResult> good = evaluate("for (int i = 0; i < 3; i++) { r = s.charAt(i) + r; }", USE_A_LOOP, NO_REVERSE);
        List<CheckResult> bad = evaluate("System.out.println(new StringBuilder(s).reverse());", USE_A_LOOP, NO_REVERSE);

        assertTrue(good.get(0).passed());
        assertTrue(good.get(1).passed());
        assertFalse(bad.get(0).passed());
        assertEquals("Not found in your code.", bad.get(0).message());
        assertFalse(bad.get(1).passed());
        assertEquals("Do not use reverse()", bad.get(1).label());
        assertEquals(CheckKind.STRUCTURE, bad.get(1).kind());
    }

    @Test
    void commentsAndStringsDoNotCount() {
        String code = "// for (int i = 0; ...) would be nice\n"
                + "/* while (true) */\n"
                + "System.out.println(\"for (x) and .reverse()\");\n"
                + "char c = '\\''; String block = \"\"\"\n  while (true)\n  \"\"\";";

        List<CheckResult> checks = evaluate(code, USE_A_LOOP, NO_REVERSE);

        assertFalse(checks.get(0).passed(), "a loop in a comment or string is not a loop");
        assertTrue(checks.get(1).passed(), "reverse( inside a string is not a call");
    }

    @Test
    void theCleanerKeepsRealCodeAndLineBreaks() {
        String cleaned = JavaSourceCleaner.withoutCommentsAndStrings("int a = 1; // one\nString s = \"x\\\"y\"; int b = 2;");

        assertEquals("int a = 1; \nString s = \"\"; int b = 2;", cleaned);
    }

    @Test
    void aBrokenRuleIsSkippedInsteadOfFailingTheStudent() {
        List<CheckResult> checks = evaluate("int x;", new RuleSpec(RuleKind.REQUIRED, "for (", "Use a loop"));

        assertTrue(checks.get(0).passed());
        assertTrue(checks.get(0).message().contains("skipped"));
    }

    @Test
    void aPatternThatWouldTakeForeverIsStopped() {
        String code = "String s = x" + "a".repeat(40) + ";";
        long start = System.nanoTime();

        List<CheckResult> checks = evaluate(code, new RuleSpec(RuleKind.REQUIRED, "(\\w*a){10}z", "Never ends"));

        long millis = (System.nanoTime() - start) / 1_000_000;
        assertTrue(millis < 5000, "took " + millis + " ms");
        assertTrue(checks.get(0).message().contains("skipped"));
    }

    @Test
    void itOnlyAppliesToLessonsWithRulesAndNeverNeedsToRunTheCode() {
        GradingSpec withRules = new GradingSpec(1L, "t", OutputMatchMode.EXACT, List.of(), List.of(USE_A_LOOP));
        GradingSpec withoutRules = new GradingSpec(1L, "t", OutputMatchMode.EXACT, List.of(), null);

        assertTrue(strategy.appliesTo(withRules));
        assertFalse(strategy.appliesTo(withoutRules));
        assertFalse(strategy.needsExecution());
    }
}
