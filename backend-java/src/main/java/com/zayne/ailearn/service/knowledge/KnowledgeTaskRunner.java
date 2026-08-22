package com.zayne.ailearn.service.knowledge;

import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Lazy;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

/**
 * 知识库文档异步处理执行器（解析+向量化耗时长，避免阻塞上传接口）。
 */
@Slf4j
@Service
public class KnowledgeTaskRunner {

    private final KnowledgeService knowledgeService;

    public KnowledgeTaskRunner(@Lazy KnowledgeService knowledgeService) {
        this.knowledgeService = knowledgeService;
    }

    @Async("quizTaskExecutor")
    public void process(String docId, Long userId, String filePath, String fileType) {
        try {
            knowledgeService.parseAndEmbed(docId, userId, filePath, fileType);
        } catch (Exception e) {
            log.error("document_task_failed docId={}", docId, e);
        }
    }
}
