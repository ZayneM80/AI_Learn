package com.zayne.ailearn.dto.quiz;

import java.time.Instant;
import java.util.List;

/** 闯关详情，序列化为：quiz_id/title/summary/user_input/questions/answer_records/report/created_at */
public record QuizDetailResponse(
        String quizId,
        String title,
        String summary,
        String userInput,
        List<Question> questions,
        List<AnswerRecordDto> answerRecords,
        ReportData report,
        Instant createdAt
) {}
