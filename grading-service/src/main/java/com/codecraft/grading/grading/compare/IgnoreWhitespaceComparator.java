package com.codecraft.grading.grading.compare;

import java.util.Arrays;

public class IgnoreWhitespaceComparator implements OutputComparator {

    @Override
    public boolean matches(String expected, String actual) {
        return Arrays.equals(words(expected), words(actual));
    }

    private static String[] words(String text) {
        String trimmed = text == null ? "" : text.strip();
        return trimmed.isEmpty() ? new String[0] : trimmed.split("\\s+");
    }
}
