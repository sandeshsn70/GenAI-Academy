package com.genaiacademy.domain;

/** Spaced repetition with five boxes. Keep in step with frontend/js/views/flashcards.js. */
public final class Leitner {
    private Leitner() {}

    private static final int[] DAYS = {0, 1, 3, 7, 16, 35};

    public record Next(int box, int inDays) {}

    public static Next review(int currentBox, boolean known) {
        int box = known ? Math.min(Math.max(currentBox, 0) + 1, 5) : 1;
        return new Next(box, known ? DAYS[box] : 0);
    }
}
