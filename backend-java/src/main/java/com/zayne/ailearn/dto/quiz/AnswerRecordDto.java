package com.zayne.ailearn.dto.quiz;

import java.util.List;

/**
 * 单题答题记录 DTO（注意与 domain.AnswerRecord 数据库实体区分）。
 * 序列化为：question_id/selected_answers/is_correct/duration_ms
 */
public record AnswerRecordDto(
        String questionId,
        List<String> selectedAnswers,
        Boolean isCorrect,
        Integer durationMs
) {}
