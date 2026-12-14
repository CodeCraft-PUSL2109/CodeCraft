package com.codecraft.grading.grading.compare;

import com.codecraft.grading.dto.remote.GradingSpec.OutputMatchMode;

public interface OutputComparator {

    boolean matches(String expected, String actual);

    static OutputComparator forMode(OutputMatchMode mode) {
        if (mode == null) {
            return new ExactComparator();
        }
        switch (mode) {
            case IGNORE_CASE:
                return new IgnoreCaseComparator();
            case IGNORE_WHITESPACE:
                return new IgnoreWhitespaceComparator();
            default:
                return new ExactComparator();
        }
    }

    static String tidy(String text) {
        if (text == null) {
            return "";
        }
        String[] lines = text.replace("\r\n", "\n").replace('\r', '\n').split("\n", -1);
        StringBuilder result = new StringBuilder();
        for (int i = 0; i < lines.length; i++) {
            if (i > 0) {
                result.append('\n');
            }
            result.append(lines[i].stripTrailing());
        }
        int end = result.length();
        while (end > 0 && result.charAt(end - 1) == '\n') {
            end--;
        }
        return result.substring(0, end);
    }
}
