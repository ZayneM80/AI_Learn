package com.zayne.ailearn.dto.quiz;

/** 出题任务状态响应，序列化为：task_id/status/result/error_message */
public record QuizTaskStatus(
        String taskId,
        String status,
        QuizData result,
        String errorMessage
) {}
