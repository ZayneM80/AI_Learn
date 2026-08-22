package com.zayne.ailearn.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.zayne.ailearn.domain.QuizTask;
import com.zayne.ailearn.dto.quiz.QuizData;
import com.zayne.ailearn.dto.quiz.QuizGenerateRequest;
import com.zayne.ailearn.repository.QuizTaskRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Lazy;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

/**
 * 异步出题任务执行器。
 *
 * <p>用 {@link Async @Async} + {@code quizTaskExecutor} 线程池异步执行，
 * 通过 {@code @Lazy} 注入 QuizService 避免循环依赖。
 */
@Slf4j
@Service
public class QuizTaskRunner {

    private final QuizService quizService;
    private final QuizTaskRepository quizTaskRepository;
    private final ObjectMapper objectMapper;

    public QuizTaskRunner(@Lazy QuizService quizService,
                          QuizTaskRepository quizTaskRepository,
                          ObjectMapper objectMapper) {
        this.quizService = quizService;
        this.quizTaskRepository = quizTaskRepository;
        this.objectMapper = objectMapper;
    }

    @Async("quizTaskExecutor")
    public void run(String taskId, QuizGenerateRequest req, Long userId) {
        try {
            updateStatus(taskId, "running", null, null);
            QuizData result = quizService.generateQuizCore(req, userId);
            updateStatus(taskId, "completed", toJson(result), null);
            log.info("quiz_task_completed taskId={} quizId={}", taskId, result.quizId());
        } catch (Exception e) {
            log.error("quiz_task_failed taskId={}", taskId, e);
            updateStatus(taskId, "failed", null, e.getMessage());
        }
    }

    private void updateStatus(String taskId, String status, String resultJson, String errorMessage) {
        QuizTask task = quizTaskRepository.findByTaskId(taskId)
                .orElseThrow(() -> new IllegalStateException("任务不存在: " + taskId));
        task.setStatus(status);
        if (resultJson != null) {
            task.setResultJson(resultJson);
        }
        if (errorMessage != null) {
            String msg = errorMessage.length() > 500 ? errorMessage.substring(0, 500) : errorMessage;
            task.setErrorMessage(msg);
        }
        quizTaskRepository.save(task);
    }

    private String toJson(Object obj) {
        try {
            return objectMapper.writeValueAsString(obj);
        } catch (JsonProcessingException e) {
            log.error("json_serialize_failed", e);
            return null;
        }
    }
}
