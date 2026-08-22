package com.zayne.ailearn.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.zayne.ailearn.common.exception.BusinessException;
import com.zayne.ailearn.common.exception.ContentFilterException;
import com.zayne.ailearn.common.exception.QuizGenerationException;
import com.zayne.ailearn.domain.QuizSession;
import com.zayne.ailearn.domain.QuizTask;
import com.zayne.ailearn.dto.quiz.Question;
import com.zayne.ailearn.dto.quiz.QuizData;
import com.zayne.ailearn.dto.quiz.QuizGenerateRequest;
import com.zayne.ailearn.dto.quiz.QuizTaskCreateResponse;
import com.zayne.ailearn.dto.quiz.QuizTaskStatus;
import com.zayne.ailearn.llm.QuizGenerator;
import com.zayne.ailearn.llm.QuizOutput;
import com.zayne.ailearn.repository.QuizSessionRepository;
import com.zayne.ailearn.repository.QuizTaskRepository;
import com.zayne.ailearn.security.ContentFilter;
import com.zayne.ailearn.service.knowledge.KnowledgeService;
import com.zayne.ailearn.service.search.SearchService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * 出题服务：同步出题 + 异步任务 + 轮询。
 *
 * <p>联网搜索（百炼搜索）/ 知识库 RAG 均已接入。
 */
@Slf4j
@Service
public class QuizService {

    private final QuizGenerator quizGenerator;
    private final QuizSessionRepository quizSessionRepository;
    private final QuizTaskRepository quizTaskRepository;
    private final ObjectMapper objectMapper;
    private final QuizTaskRunner quizTaskRunner;
    private final SearchService searchService;
    private final KnowledgeService knowledgeService;

    public QuizService(QuizGenerator quizGenerator,
                       QuizSessionRepository quizSessionRepository,
                       QuizTaskRepository quizTaskRepository,
                       ObjectMapper objectMapper,
                       QuizTaskRunner quizTaskRunner,
                       SearchService searchService,
                       KnowledgeService knowledgeService) {
        this.quizGenerator = quizGenerator;
        this.quizSessionRepository = quizSessionRepository;
        this.quizTaskRepository = quizTaskRepository;
        this.objectMapper = objectMapper;
        this.quizTaskRunner = quizTaskRunner;
        this.searchService = searchService;
        this.knowledgeService = knowledgeService;
    }

    /** 同步出题 */
    public QuizData handleQuizGenerate(QuizGenerateRequest req, Long userId) {
        validate(req);
        return generateQuizCore(req, userId);
    }

    /** 异步创建出题任务，立即返回 taskId 供前端轮询 */
    public QuizTaskCreateResponse createQuizTask(QuizGenerateRequest req, Long userId) {
        validate(req);
        String taskId = "task_" + UUID.randomUUID().toString().replace("-", "").substring(0, 16);

        QuizTask task = new QuizTask();
        task.setTaskId(taskId);
        task.setUserId(userId);
        task.setStatus("pending");
        task.setUserInput(req.userInput());
        task.setQuestionCount(req.questionCount() == null ? 5 : req.questionCount());
        task.setDifficulty(req.difficulty() == null ? "mixed" : req.difficulty());
        quizTaskRepository.save(task);

        quizTaskRunner.run(taskId, req, userId);
        return new QuizTaskCreateResponse(taskId);
    }

    /**
     * 轮询任务状态（V3 · 多用户安全版）。
     * <p>安全策略：先按 (taskId, userId) 联合查；查不到直接 404（不提示"你无权访问"，防止暴力枚举 taskId 是否存在）。
     * 内部异步线程（QuizTaskRunner）里的 taskId 查询，走的是 findByTaskId（没有 userId）——因为异步线程没有 JWT，
     * 但 taskRunner 自己传了 userId 创建任务时绑定的，RLS 兜底在 DB 层也只会看到自己 owner 的行。
     */
    public QuizTaskStatus getQuizTaskStatus(String taskId, Long userId) {
        QuizTask task = quizTaskRepository.findByTaskIdAndUserId(taskId, userId)
                .orElseThrow(() -> new BusinessException(4040, 404, "任务不存在"));
        QuizData result = null;
        if (task.getResultJson() != null) {
            result = parseJson(task.getResultJson(), QuizData.class);
        }
        return new QuizTaskStatus(task.getTaskId(), task.getStatus(), result, task.getErrorMessage());
    }

    /** 核心生成逻辑：被同步出题与异步任务共用 */
    public QuizData generateQuizCore(QuizGenerateRequest req, Long userId) {
        int questionCount = req.questionCount() == null ? 5 : req.questionCount();
        String difficulty = req.difficulty() == null ? "mixed" : req.difficulty();

        // 联网搜索 / RAG 注入上下文
        String searchContext = fetchContext(req, userId);

        QuizOutput output;
        try {
            output = quizGenerator.generate(req.userInput(), questionCount, difficulty, searchContext);
        } catch (Exception e) {
            log.error("quiz_generation_failed", e);
            throw new QuizGenerationException("题库生成失败：" + e.getMessage());
        }
        if (output == null || output.questions() == null || output.questions().isEmpty()) {
            throw new QuizGenerationException("题库生成失败：模型返回为空");
        }

        String quizId = "quiz_" + UUID.randomUUID().toString().replace("-", "").substring(0, 12);
        List<Question> questions = new ArrayList<>(output.questions().stream()
                .map(q -> new Question(q.id(), q.type(), q.stem(), q.options(), q.answer(),
                        q.explanation(), q.knowledgePoint(), q.difficulty()))
                .toList());
        QuizData quizData = new QuizData(quizId, output.title(), output.summary(), questions);

        saveQuizSession(quizId, userId, quizData, req.userInput());
        return quizData;
    }

    /**
     * 获取出题参考资料上下文。
     * 联网搜索（百炼搜索）；若 req.docId() 非空，接入 RAG 知识库检索。
     */
    private String fetchContext(QuizGenerateRequest req, Long userId) {
        if (req.docId() != null && !req.docId().isBlank()) {
            String ragContext = knowledgeService.retrieveContext(req.docId(), userId, req.userInput());
            if (!ragContext.isBlank()) {
                return ragContext;
            }
        }
        return searchService.fetchKnowledge(req.userInput());
    }

    private void validate(QuizGenerateRequest req) {
        if (!ContentFilter.isSafe(req.userInput())) {
            throw new ContentFilterException("输入内容包含不合规信息");
        }
    }

    private void saveQuizSession(String quizId, Long userId, QuizData quizData, String userInput) {
        try {
            QuizSession s = new QuizSession();
            s.setQuizId(quizId);
            s.setUserId(userId);
            s.setTitle(quizData.title());
            s.setSummary(quizData.summary());
            s.setUserInput(userInput);
            s.setQuestionsJson(toJson(quizData.questions()));
            quizSessionRepository.save(s);
        } catch (Exception e) {
            log.error("quiz_session_save_failed quizId={}", quizId, e);
        }
    }

    private String toJson(Object obj) {
        try {
            return objectMapper.writeValueAsString(obj);
        } catch (JsonProcessingException e) {
            throw new QuizGenerationException("数据序列化失败");
        }
    }

    private <T> T parseJson(String json, Class<T> clazz) {
        try {
            return objectMapper.readValue(json, clazz);
        } catch (JsonProcessingException e) {
            log.error("json_parse_failed", e);
            throw new BusinessException(5000, 500, "数据解析失败");
        }
    }
}
