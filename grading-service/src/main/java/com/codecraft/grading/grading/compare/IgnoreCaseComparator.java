package com.codecraft.grading.grading.compare;

import java.util.Locale;

public class IgnoreCaseComparator implements OutputComparator {

    @Override
    public boolean matches(String expected, String actual) {
        return OutputComparator.tidy(expected).toLowerCase(Locale.ROOT)
                .equals(OutputComparator.tidy(actual).toLowerCase(Locale.ROOT));
    }
}
