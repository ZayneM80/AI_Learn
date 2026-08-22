package com.zayne.ailearn.dto.quiz;

import java.time.Instant;

/** 闯关历史项，序列化为：quiz_id/title/accuracy/question_count/created_at */
public record QuizHistoryItem(
        String quizId,
        String title,
        Double accuracy,
        Integer questionCount,
        Instant createdAt
) {}
