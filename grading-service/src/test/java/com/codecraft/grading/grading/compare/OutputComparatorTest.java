package com.codecraft.grading.grading.compare;

import com.codecraft.grading.dto.remote.GradingSpec.OutputMatchMode;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OutputComparatorTest {

    @Test
    void everyModeForgivesLineEndingsTrailingSpacesAndFinalEmptyLines() {
        for (OutputMatchMode mode : OutputMatchMode.values()) {
            OutputComparator comparator = OutputComparator.forMode(mode);
            assertTrue(comparator.matches("3\n2\n1", "3\r\n2 \n1\n\n"), mode.name());
        }
    }

    @Test
    void exactCaresAboutCaseAndSpacesInsideALine() {
        OutputComparator exact = OutputComparator.forMode(OutputMatchMode.EXACT);

        assertTrue(exact.matches("Lift off!", "Lift off!"));
        assertFalse(exact.matches("Lift off!", "lift off!"));
        assertFalse(exact.matches("Lift off!", "Lift  off!"));
        assertFalse(exact.matches("7", "\n7"));
        assertFalse(exact.matches("7", ""));
    }

    @Test
    void ignoreCaseOnlyForgivesCapitalLetters() {
        OutputComparator comparator = OutputComparator.forMode(OutputMatchMode.IGNORE_CASE);

        assertTrue(comparator.matches("Even", "EVEN\n"));
        assertFalse(comparator.matches("Even", "Odd"));
    }

    @Test
    void ignoreWhitespaceOnlyComparesTheWords() {
        OutputComparator comparator = OutputComparator.forMode(OutputMatchMode.IGNORE_WHITESPACE);

        assertTrue(comparator.matches("1 2 3", "1\n2\n   3"));
        assertTrue(comparator.matches("", "  \n "));
        assertFalse(comparator.matches("1 2 3", "1 2"));
        assertFalse(comparator.matches("a b", "A B"));
    }

    @Test
    void noModeMeansExact() {
        assertTrue(OutputComparator.forMode(null) instanceof ExactComparator);
        assertEquals("", OutputComparator.tidy(null));
    }
}
