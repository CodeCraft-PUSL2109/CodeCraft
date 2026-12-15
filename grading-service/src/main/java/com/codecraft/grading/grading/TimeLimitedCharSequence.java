package com.codecraft.grading.grading;

import java.time.Duration;

final class TimeLimitedCharSequence implements CharSequence {

    static final class TimeLimitReached extends RuntimeException {
        TimeLimitReached() {
            super("The pattern took too long to check.", null, false, false);
        }
    }

    private final CharSequence text;
    private final long deadlineNanos;
    private int reads;

    TimeLimitedCharSequence(CharSequence text, Duration limit) {
        this(text, System.nanoTime() + limit.toNanos());
    }

    private TimeLimitedCharSequence(CharSequence text, long deadlineNanos) {
        this.text = text;
        this.deadlineNanos = deadlineNanos;
    }

    @Override
    public char charAt(int index) {
        if ((++reads & 0xFFF) == 0 && System.nanoTime() > deadlineNanos) {
            throw new TimeLimitReached();
        }
        return text.charAt(index);
    }

    @Override
    public int length() {
        return text.length();
    }

    @Override
    public CharSequence subSequence(int start, int end) {
        return new TimeLimitedCharSequence(text.subSequence(start, end), deadlineNanos);
    }

    @Override
    public String toString() {
        return text.toString();
    }
}
