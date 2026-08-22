package com.zayne.ailearn.service;

import at.favre.lib.crypto.bcrypt.BCrypt;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.zayne.ailearn.common.exception.AuthenticationException;
import com.zayne.ailearn.common.exception.BusinessException;
import com.zayne.ailearn.config.AppProperties;
import com.zayne.ailearn.domain.AnswerRecord;
import com.zayne.ailearn.domain.QuizSession;
import com.zayne.ailearn.domain.Report;
import com.zayne.ailearn.domain.User;
import com.zayne.ailearn.dto.quiz.AnswerRecordDto;
import com.zayne.ailearn.dto.quiz.Question;
import com.zayne.ailearn.dto.quiz.QuizDetailResponse;
import com.zayne.ailearn.dto.quiz.QuizHistoryItem;
import com.zayne.ailearn.dto.quiz.QuizHistoryList;
import com.zayne.ailearn.dto.quiz.ReportData;
import com.zayne.ailearn.dto.user.LoginRequest;
import com.zayne.ailearn.dto.user.LoginResponse;
import com.zayne.ailearn.dto.user.RegisterRequest;
import com.zayne.ailearn.dto.user.UpdateProfileRequest;
import com.zayne.ailearn.dto.user.UserBrief;
import com.zayne.ailearn.dto.user.UserProfile;
import com.zayne.ailearn.repository.AnswerRecordRepository;
import com.zayne.ailearn.repository.QuizSessionRepository;
import com.zayne.ailearn.repository.ReportRepository;
import com.zayne.ailearn.repository.UserRepository;
import com.zayne.ailearn.security.JwtUtil;
import com.zayne.ailearn.service.storage.StorageService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * 用户服务：账号密码登录 + 资料统计 + 闯关历史/详情。
 */
@Slf4j
@Service
public class UserService {

    private final UserRepository userRepository;
    private final QuizSessionRepository quizSessionRepository;
    private final AnswerRecordRepository answerRecordRepository;
    private final ReportRepository reportRepository;
    private final JwtUtil jwtUtil;
    private final ObjectMapper objectMapper;
    private final AppProperties appProperties;
    private final StorageService storageService;

    public UserService(UserRepository userRepository,
                       QuizSessionRepository quizSessionRepository,
                       AnswerRecordRepository answerRecordRepository,
                       ReportRepository reportRepository,
                       JwtUtil jwtUtil,
                       ObjectMapper objectMapper,
                       AppProperties appProperties,
                       StorageService storageService) {
        this.userRepository = userRepository;
        this.quizSessionRepository = quizSessionRepository;
        this.answerRecordRepository = answerRecordRepository;
        this.reportRepository = reportRepository;
        this.jwtUtil = jwtUtil;
        this.objectMapper = objectMapper;
        this.appProperties = appProperties;
        this.storageService = storageService;
    }

    @Transactional
    public LoginResponse register(RegisterRequest req) {
        if (userRepository.existsByUsername(req.username())) {
            throw new BusinessException(4009, 409, "用户名已存在");
        }
        User u = new User();
        u.setUsername(req.username());
        u.setPassword(BCrypt.withDefaults().hashToString(12, req.password().toCharArray()));
        u.setNickname(req.username());
        userRepository.save(u);
        String token = jwtUtil.createToken(u.getId(), u.getUsername());
        return new LoginResponse(token, toBrief(u));
    }

    public LoginResponse login(LoginRequest req) {
        User u = userRepository.findByUsername(req.username())
                .orElseThrow(AuthenticationException::badCredentials);
        if (!BCrypt.verifyer().verify(req.password().toCharArray(), u.getPassword()).verified) {
            throw AuthenticationException.badCredentials();
        }
        String token = jwtUtil.createToken(u.getId(), u.getUsername());
        return new LoginResponse(token, toBrief(u));
    }

    public UserProfile getProfile(Long userId) {
        User u = userRepository.findById(userId)
                .orElseThrow(() -> new AuthenticationException("用户不存在"));
        long quizCount = quizSessionRepository.countByUserId(userId);
        AnswerRecordRepository.UserAnswerStats stats = answerRecordRepository.aggregateUserStats(userId);
        long totalQ = stats.getTotalQuestions() == null ? 0L : stats.getTotalQuestions();
        long correctQ = stats.getCorrectCount() == null ? 0L : stats.getCorrectCount();
        int correctCount = (int) correctQ;
        // 全局正确率 = 总答对数 / 总答题数 × 100，四舍五入到整数，避免浮点长尾。
        // （不用 AVG(accuracy) 的按次平均：按次平均会因为每次题数不同导致口径对不上卡片上的「答对题数」）
        int avg = totalQ == 0 ? 0 : (int) Math.round((double) correctQ * 100.0 / totalQ);
        return new UserProfile(u.getId(), u.getNickname(), u.getAvatarUrl(), u.getTotalXp(),
                (int) quizCount, correctCount, (double) avg);
    }

    @Transactional
    public void updateProfile(Long userId, UpdateProfileRequest req) {
        User u = userRepository.findById(userId)
                .orElseThrow(() -> new AuthenticationException("用户不存在"));
        if (req.nickname() != null && !req.nickname().isBlank()) {
            u.setNickname(req.nickname());
        }
        if (req.avatarUrl() != null && !req.avatarUrl().isBlank()) {
            u.setAvatarUrl(req.avatarUrl());
        }
        userRepository.save(u);
    }

    /**
     * 上传自定义头像（V3 · 按用户分桶存储 + 真实 MIME 白名单校验）。
     * <p>路径：./data/users/{uid}/avatars/yyyyMMdd_{短uuid}_{原始文件名}
     * <p>URL  ：/uploads/users/{uid}/avatars/yyyyMMdd_{短uuid}_{原始文件名}
     * <p>清理：用户换头像后旧头像文件不在 users.avatar_url 白名单 → 每日凌晨 FileCleanupJob 自动删 7 天前的老头像
     */
    @Transactional
    public Map<String, String> uploadAvatar(Long userId, MultipartFile file) {
        User u = userRepository.findById(userId)
                .orElseThrow(() -> new AuthenticationException("用户不存在"));
        // 头像的白名单后缀 + 真实字节头校验 + 大小限制 → 全部统一放在 StorageService 里了
        StorageService.StorageResult r = storageService.saveAvatar(userId, file);
        u.setAvatarUrl(r.accessUrl());
        userRepository.save(u);
        return Map.of("avatar_url", r.accessUrl());
    }

    public QuizHistoryList getQuizHistory(Long userId, int page, int pageSize) {
        Page<QuizSession> p = quizSessionRepository.findByUserIdOrderByCreatedAtDesc(
                userId, PageRequest.of(Math.max(0, page - 1), pageSize));
        List<QuizHistoryItem> items = new ArrayList<>();
        for (QuizSession qs : p.getContent()) {
            // ★ V3 安全：列表是按 userId 过滤出来的 QuizSession，里面的 quizId 肯定 owner=userId，
            //   但我们依然用 findByQuizIdAndUserId 查答题记录，防止 quizId 被篡改时拿到错误 owner 的答题数据
            AnswerRecord ar = answerRecordRepository.findByQuizIdAndUserId(qs.getQuizId(), userId).orElse(null);
            double accuracy = ar != null ? ar.getAccuracy().doubleValue() : 0.0;
            int qCount = ar != null ? ar.getTotalQuestions() : 0;
            items.add(new QuizHistoryItem(qs.getQuizId(), qs.getTitle(), accuracy, qCount, qs.getCreatedAt()));
        }
        return new QuizHistoryList(items, p.getTotalElements(), page, pageSize);
    }

    public QuizDetailResponse getQuizDetail(Long userId, String quizId) {
        // ★ V3 安全：只查 (quizId, userId) 联合命中的 QuizSession；查不到直接 404。
        //   这样用户 A 在 URL 里把 quizId 改成 B 的会直接"闯关记录不存在"，
        //   不会区分「真的不存在」和「存在但不是你的」→ 防止暴力枚举 quizId。
        QuizSession qs = quizSessionRepository.findByQuizIdAndUserId(quizId, userId)
                .orElseThrow(() -> new BusinessException(4040, 404, "闯关记录不存在"));
        List<Question> questions = parseJson(qs.getQuestionsJson(), new TypeReference<>() {});
        List<AnswerRecordDto> records = answerRecordRepository.findByQuizIdAndUserId(quizId, userId)
                .map(ar -> parseJson(ar.getRecordsJson(), new TypeReference<List<AnswerRecordDto>>() {}))
                .orElse(null);
        ReportData report = reportRepository.findByQuizIdAndUserId(quizId, userId)
                .map(r -> parseJson(r.getReportJson(), ReportData.class))
                .orElse(null);
        return new QuizDetailResponse(qs.getQuizId(), qs.getTitle(), qs.getSummary(),
                qs.getUserInput(), questions, records, report, qs.getCreatedAt());
    }

    private UserBrief toBrief(User u) {
        return new UserBrief(u.getId(), u.getNickname(), u.getAvatarUrl(), u.getTotalXp());
    }

    private <T> T parseJson(String json, TypeReference<T> type) {
        try {
            return objectMapper.readValue(json, type);
        } catch (JsonProcessingException e) {
            log.error("json_parse_failed", e);
            throw new BusinessException(5000, 500, "数据解析失败");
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