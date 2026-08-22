package com.zayne.ailearn.common.exception;

/** 出题失败（500 / code 5001）。 */
public class QuizGenerationException extends BusinessException {

    public QuizGenerationException(String message) {
        super(5001, 500, message);
    }
}
