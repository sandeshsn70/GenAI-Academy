package com.genaiacademy;

import static org.junit.jupiter.api.Assertions.*;

import com.genaiacademy.domain.*;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class DomainTest {
    @Test
    void scoring() {
        assertEquals(2, Scoring.grade(Set.of(1L, 2L), Set.of(2L, 1L), 2, 0.5).awarded());
        assertEquals(-0.5, Scoring.grade(Set.of(1L, 2L), Set.of(1L), 2, 0.5).awarded());
        assertEquals(0, Scoring.grade(Set.of(1L), Set.of(), 2, 0.5).awarded());
        assertEquals(0, Scoring.percent(-3, 10));
        assertEquals(70, Scoring.percent(7, 10));
    }

    @Test
    void spacedRepetition() {
        assertEquals(new Leitner.Next(1, 1), Leitner.review(0, true));
        assertEquals(new Leitner.Next(5, 35), Leitner.review(5, true));
        assertEquals(new Leitner.Next(1, 0), Leitner.review(4, false));
    }

    @Test
    void starsAndStreaks() {
        assertEquals(0, Progression.stars(59, 60));
        assertEquals(1, Progression.stars(60, 60));
        assertEquals(3, Progression.stars(100, 60));
        var today = LocalDate.of(2026, 3, 1);
        assertEquals(2, Progression.streak(List.of(today.minusDays(1), today.minusDays(2)), today));
        assertEquals(0, Progression.streak(List.of(today.minusDays(2)), today));
    }

    @Test
    void outputAndCsv() {
        assertTrue(OutputCompare.matches("1 2\n3", "1 2  \r\n3\n\n"));
        assertFalse(OutputCompare.matches("1 2", "12"));
        var rows = Csv.parse("front,back\n\"a, \"\"b\"\"\",\"line1\nline2\"\n\n");
        assertEquals(1, rows.size());
        assertEquals("a, \"b\"", rows.get(0).get("front"));
        assertThrows(IllegalArgumentException.class, () -> Csv.parse("a\n\"open"));
    }
}
