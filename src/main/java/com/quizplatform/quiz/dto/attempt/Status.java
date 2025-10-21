package com.quizplatform.quiz.dto.attempt;

public enum Status {

    IN_PROGRESS("IN_PROGRESS"),
    SUBMITTED("SUBMITTED"),
    GRADED("GRADED");

    private final String value;

    Status(String value) {
        this.value = value;
    }

    public String getValue() {
        return value;
    }
}
