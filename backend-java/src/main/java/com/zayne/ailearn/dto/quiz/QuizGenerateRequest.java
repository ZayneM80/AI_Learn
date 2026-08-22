package com.zayne.ailearn.dto.quiz;

import jakarta.validation.constraints.NotBlank;

/**
 * 生成题库请求，序列化为：user_input/question_count/difficulty/doc_id
 */
public record QuizGenerateRequest(
        @NotBlank String userInput,
        Integer questionCount,
        String difficulty,
        String docId
) {}
