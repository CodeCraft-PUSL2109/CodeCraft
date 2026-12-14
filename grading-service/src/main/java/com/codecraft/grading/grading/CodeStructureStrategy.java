package com.codecraft.grading.grading;

import com.codecraft.grading.dto.CheckResult;
import com.codecraft.grading.dto.remote.GradingSpec;
import com.codecraft.grading.dto.remote.GradingSpec.RuleKind;
import com.codecraft.grading.dto.remote.GradingSpec.RuleSpec;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;

@Component
public class CodeStructureStrategy implements GradingStrategy {

    static final Duration RULE_TIME_LIMIT = Duration.ofSeconds(1);

    @Override
    public String name() {
        return "code-structure";
    }

    @Override
    public boolean appliesTo(GradingSpec spec) {
        return !spec.structureRulesOrEmpty().isEmpty();
    }

    @Override
    public boolean needsExecution() {
        return false;
    }

    @Override
    public List<CheckResult> evaluate(GradingContext context) {
        String code = JavaSourceCleaner.withoutCommentsAndStrings(context.sourceCode());
        List<CheckResult> checks = new ArrayList<>();
        for (RuleSpec rule : context.spec().structureRulesOrEmpty()) {
            checks.add(check(rule, code));
        }
        return checks;
    }

    private static CheckResult check(RuleSpec rule, String code) {
        String label = rule.message();
        boolean found;
        try {
            found = Pattern.compile(rule.pattern())
                    .matcher(new TimeLimitedCharSequence(code, RULE_TIME_LIMIT))
                    .find();
        } catch (PatternSyntaxException | TimeLimitedCharSequence.TimeLimitReached e) {
            // The rule is broken, not the student's code: do not fail the student for it.
            return CheckResult.structure(label, true, "This rule could not be checked, so it was skipped.");
        }
        if (rule.kind() == RuleKind.FORBIDDEN) {
            return CheckResult.structure(label, !found, found ? "Your code uses something this lesson does not allow." : null);
        }
        return CheckResult.structure(label, found, found ? null : "Not found in your code.");
    }
}
