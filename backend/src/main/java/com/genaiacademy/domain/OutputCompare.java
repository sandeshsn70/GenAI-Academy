package com.genaiacademy.domain;

public final class OutputCompare {
    private OutputCompare() {}

    /** Ignores line-ending style, trailing spaces and trailing blank lines. */
    public static boolean matches(String expected, String actual) {
        return normalise(expected).equals(normalise(actual));
    }

    private static String normalise(String s) {
        return s.replace("\r\n", "\n").replaceAll("(?m)[ \\t]+$", "").replaceAll("\\n+$", "");
    }
}
