package com.codecraft.lesson.dto;

import com.codecraft.lesson.dto.LessonRequest.StructureRuleRequest;
import com.codecraft.lesson.dto.LessonRequest.TestCaseRequest;
import com.codecraft.lesson.model.Difficulty;
import com.codecraft.lesson.model.OutputMatchMode;
import com.codecraft.lesson.model.RuleKind;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;

import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LessonRequestValidationTest {

    private static final ValidatorFactory FACTORY = Validation.buildDefaultValidatorFactory();
    private static final Validator VALIDATOR = FACTORY.getValidator();

    @AfterAll
    static void closeFactory() {
        FACTORY.close();
    }

    private static Set<String> badFields(LessonRequest request) {
        return VALIDATOR.validate(request).stream()
                .map(ConstraintViolation::getPropertyPath)
                .map(Object::toString)
                .collect(Collectors.toSet());
    }

    private static LessonRequest valid() {
        return new LessonRequest("Doubling", "Basics", Difficulty.BEGINNER, "Read n, print 2n.",
                "public class Main { }", OutputMatchMode.EXACT,
                List.of(new TestCaseRequest("2", "4", false)),
                List.of(new StructureRuleRequest(RuleKind.REQUIRED, "\\*", "Multiply")));
    }

    @Test
    void aGoodRequestHasNoProblems() {
        assertTrue(badFields(valid()).isEmpty());
    }

    @Test
    void blankTextAndMissingChoicesAreReported() {
        LessonRequest request = new LessonRequest(" ", "", null, "", " ", null, List.of(new TestCaseRequest("1", "1", false)), null);

        assertEquals(Set.of("title", "topic", "difficulty", "theory", "starterCode", "outputMatch"), badFields(request));
    }

    @Test
    void aLessonNeedsOneToTwentyTests() {
        LessonRequest none = new LessonRequest("T", "Basics", Difficulty.BEGINNER, "x", "class Main {}",
                OutputMatchMode.EXACT, List.of(), List.of());
        LessonRequest tooMany = new LessonRequest("T", "Basics", Difficulty.BEGINNER, "x", "class Main {}",
                OutputMatchMode.EXACT, Collections.nCopies(21, new TestCaseRequest("1", "1", false)), List.of());

        assertEquals(Set.of("testCases"), badFields(none));
        assertEquals(Set.of("testCases"), badFields(tooMany));
    }

    @Test
    void eachTestAndRuleIsCheckedToo() {
        LessonRequest request = new LessonRequest("T", "Basics", Difficulty.BEGINNER, "x", "class Main {}",
                OutputMatchMode.EXACT,
                List.of(new TestCaseRequest("1", "1", false), new TestCaseRequest("2", null, true)),
                List.of(new StructureRuleRequest(null, " ", "")));

        assertEquals(Set.of("testCases[1].expectedOutput", "structureRules[0].kind", "structureRules[0].pattern",
                "structureRules[0].message"), badFields(request));
    }
}
