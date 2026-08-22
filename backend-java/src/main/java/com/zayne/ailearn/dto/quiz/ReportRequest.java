package com.zayne.ailearn.dto.quiz;

import jakarta.validation.constraints.NotBlank;

import java.util.List;

/** 生成复盘报告请求，序列化为：quiz_id/topic/questions/answer_records */
public record ReportRequest(
        @NotBlank String quizId,
        @NotBlank String topic,
        List<Question> questions,
        List<AnswerRecordDto> answerRecords
) {}
