package com.codecraft.grading.grading.compare;

public class ExactComparator implements OutputComparator {

    @Override
    public boolean matches(String expected, String actual) {
        return OutputComparator.tidy(expected).equals(OutputComparator.tidy(actual));
    }
}
