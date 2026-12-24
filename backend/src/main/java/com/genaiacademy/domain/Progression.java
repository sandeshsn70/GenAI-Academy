package com.genaiacademy.domain;

import java.time.LocalDate;
import java.util.Collection;
import java.util.HashSet;

public final class Progression {
    private Progression() {}

    /** 0 = not passed. Above the passing score: 2 stars from 80%, 3 from 95%. */
    public static int stars(int percent, int passPercent) {
        if (percent < passPercent) return 0;
        return percent >= 95 ? 3 : percent >= 80 ? 2 : 1;
    }

    /** Consecutive days of activity ending today, or yesterday if today has none yet. */
    public static int streak(Collection<LocalDate> days, LocalDate today) {
        var set = new HashSet<>(days);
        LocalDate day = set.contains(today) ? today : today.minusDays(1);
        int n = 0;
        while (set.contains(day)) {
            n++;
            day = day.minusDays(1);
        }
        return n;
    }
}
