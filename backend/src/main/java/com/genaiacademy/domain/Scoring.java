package com.genaiacademy.domain;

import java.util.Set;

public final class Scoring {
    private Scoring() {}

    public record Mark(boolean correct, double awarded) {}

    /** All correct options and nothing else. Unanswered scores 0 and is never penalised. */
    public static Mark grade(Set<Long> correct, Set<Long> selected, double marks, double negative) {
        if (selected.isEmpty()) return new Mark(false, 0);
        boolean right = selected.equals(correct);
        return new Mark(right, right ? marks : -negative);
    }

    public static int percent(double score, double max) {
        return max <= 0 ? 0 : (int) Math.floor(Math.max(score, 0) * 100 / max + 1e-9);
    }
}
