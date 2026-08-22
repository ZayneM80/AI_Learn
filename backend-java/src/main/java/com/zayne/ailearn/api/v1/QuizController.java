package com.zayne.ailearn.api.v1;

import com.zayne.ailearn.common.ApiResponse;
import com.zayne.ailearn.dto.quiz.QuizData;
import com.zayne.ailearn.dto.quiz.QuizGenerateRequest;
import com.zayne.ailearn.dto.quiz.QuizTaskCreateResponse;
import com.zayne.ailearn.dto.quiz.QuizTaskStatus;
import com.zayne.ailearn.security.CurrentUser;
import com.zayne.ailearn.service.QuizService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

/**
 * 出题接口。
 *
 * <p>强制登录后才能使用，防止 API 被盗用。
 */
@Tag(name = "quiz")
@RestController
@RequestMapping("/api/v1/quiz")
public class QuizController {

    private final QuizService quizService;

    public QuizController(QuizService quizService) {
        this.quizService = quizService;
    }

    /** 同步生成题库 */
    @PostMapping("/generate")
    public ApiResponse<QuizData> generate(@Valid @RequestBody QuizGenerateRequest req,
                                         @CurrentUser Long userId) {
        return ApiResponse.success(quizService.handleQuizGenerate(req, userId));
    }

    /** 异步创建出题任务，返回 taskId 供轮询 */
    @PostMapping("/generate/async")
    public ApiResponse<QuizTaskCreateResponse> generateAsync(@Valid @RequestBody QuizGenerateRequest req,
                                                            @CurrentUser Long userId) {
        return ApiResponse.success(quizService.createQuizTask(req, userId));
    }

    /** 轮询异步任务状态（V3 · 多用户安全：必须校验 owner 匹配，防止 A 用户猜到 B 的 taskId 看他人出题结果） */
    @GetMapping("/task/{taskId}")
    public ApiResponse<QuizTaskStatus> taskStatus(@PathVariable String taskId,
                                                  @CurrentUser Long userId) {
        return ApiResponse.success(quizService.getQuizTaskStatus(taskId, userId));
    }
}