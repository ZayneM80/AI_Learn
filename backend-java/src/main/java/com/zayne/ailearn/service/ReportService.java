package com.zayne.ailearn.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.zayne.ailearn.common.exception.AuthenticationException;
import com.zayne.ailearn.common.exception.ReportGenerationException;
import com.zayne.ailearn.domain.AnswerRecord;
import com.zayne.ailearn.domain.QuizSession;
import com.zayne.ailearn.domain.Report;
import com.zayne.ailearn.domain.User;
import com.zayne.ailearn.dto.quiz.AnswerRecordDto;
import com.zayne.ailearn.dto.quiz.Question;
import com.zayne.ailearn.dto.quiz.ReportData;
import com.zayne.ailearn.dto.quiz.ReportRequest;
import com.zayne.ailearn.llm.ReportGenerator;
import com.zayne.ailearn.repository.AnswerRecordRepository;
import com.zayne.ailearn.repository.QuizSessionRepository;
import com.zayne.ailearn.repository.ReportRepository;
import com.zayne.ailearn.repository.UserRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

/**
 * 复盘报告服务：评分 → 调报告链 → 落库。
 */
@Slf4j
@Service
public class ReportService {

    private final ReportGenerator reportGenerator;
    private final ScoringService scoringService;
    private final ObjectMapper objectMapper;
    private final ReportRepository reportRepository;
    private final AnswerRecordRepository answerRecordRepository;
    private final QuizSessionRepository quizSessionRepository;
    private final UserRepository userRepository;

    public ReportService(ReportGenerator reportGenerator,
                         ScoringService scoringService,
                         ObjectMapper objectMapper,
                         ReportRepository reportRepository,
                         AnswerRecordRepository answerRecordRepository,
                         QuizSessionRepository quizSessionRepository,
                         UserRepository userRepository) {
        this.reportGenerator = reportGenerator;
        this.scoringService = scoringService;
        this.objectMapper = objectMapper;
        this.reportRepository = reportRepository;
        this.answerRecordRepository = answerRecordRepository;
        this.quizSessionRepository = quizSessionRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public ReportData generate(ReportRequest req, Long userId) {
        // ★ V3 · 多用户安全：生成报告之前先核对 quizId 的 owner = 当前登录用户。
        //   防止 A 用户 body 里 quizId 写成 B 的 → 读取/覆盖 B 用户的 report 记录。
        QuizSession owner = quizSessionRepository.findByQuizIdAndUserId(req.quizId(), userId)
                .orElseThrow(() -> new AuthenticationException("无权访问该闯关的报告"));

        List<Question> questions = req.questions() == null ? List.of() : req.questions();
        List<AnswerRecordDto> records = req.answerRecords() == null ? List.of() : req.answerRecords();

        ScoringService.ScoreSummary score = scoringService.score(questions, records);

        ReportData report;
        try {
            report = reportGenerator.generate(
                    owner.getTitle(),
                    toJson(questions),
                    toJson(records),
                    toJson(score)
            );
        } catch (Exception e) {
            log.error("report_generation_failed", e);
            throw new ReportGenerationException("报告生成失败：" + e.getMessage());
        }

        saveAnswerRecords(req.quizId(), userId, records, score);
        saveReport(req.quizId(), userId, report);
        awardXp(userId, score);
        return report;
    }

    /**
     * 经验值奖励：
     * - 基础：每答对 1 题 +10 XP
     * - 奖励：正确率 >= 80% 再加 50 XP（满分奖励）
     */
    private void awardXp(Long userId, ScoringService.ScoreSummary score) {
        if (userId == null || score == null) return;
        try {
            User u = userRepository.findById(userId).orElse(null);
            if (u == null) return;
            int baseXp = score.correctCount() * 10;
            int bonusXp = score.accuracy() >= 80 ? 50 : 0;
            int gained = baseXp + bonusXp;
            if (gained <= 0) return;
            int current = u.getTotalXp() == null ? 0 : u.getTotalXp();
            u.setTotalXp(current + gained);
            userRepository.save(u);
            log.info("xp_awarded userId={} gained={} base={} bonus={} accuracy={}",
                    userId, gained, baseXp, bonusXp, score.accuracy());
        } catch (Exception e) {
            log.error("xp_award_failed userId={}", userId, e);
        }
    }

    private void saveAnswerRecords(String quizId, Long userId, List<AnswerRecordDto> records,
                                   ScoringService.ScoreSummary score) {
        try {
            AnswerRecord entity = answerRecordRepository
                    .findByQuizIdAndUserId(quizId, userId).orElseGet(AnswerRecord::new);
            entity.setQuizId(quizId);
            entity.setUserId(userId);
            entity.setRecordsJson(toJson(records));
            entity.setTotalQuestions(score.totalQuestions());
            entity.setCorrectCount(score.correctCount());
            entity.setAccuracy(BigDecimal.valueOf(score.accuracy()));
            answerRecordRepository.save(entity);
        } catch (Exception e) {
            log.error("answer_record_save_failed quizId={}", quizId, e);
        }
    }

    private void saveReport(String quizId, Long userId, ReportData report) {
        try {
            Report entity = reportRepository
                    .findByQuizIdAndUserId(quizId, userId).orElseGet(Report::new);
            entity.setQuizId(quizId);
            entity.setUserId(userId);
            entity.setReportJson(toJson(report));
            reportRepository.save(entity);
        } catch (Exception e) {
            log.error("report_save_failed quizId={}", quizId, e);
        }
    }

    private String toJson(Object obj) {
        try {
            return objectMapper.writeValueAsString(obj);
        } catch (JsonProcessingException e) {
            throw new ReportGenerationException("数据序列化失败");
        }
    }
}