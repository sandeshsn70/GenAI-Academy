package com.genaiacademy.quiz;

import java.util.List;

public record QuestionInput(String kind, String category, String topic, String difficulty, String prompt,
                            String explanation, String hint, String classification, String sourceUrl,
                            Integer sourceYear, Boolean practice, List<Option> options) {
    public record Option(String body, boolean correct) {}
}
