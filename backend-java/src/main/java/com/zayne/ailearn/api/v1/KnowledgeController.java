package com.zayne.ailearn.api.v1;

import com.zayne.ailearn.common.ApiResponse;
import com.zayne.ailearn.domain.KbDocument;
import com.zayne.ailearn.security.CurrentUser;
import com.zayne.ailearn.service.knowledge.KnowledgeService;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

/**
 * 知识库接口。
 * 上传私有文档做 RAG 出题。
 */
@Tag(name = "knowledge")
@RestController
@RequestMapping("/api/v1/knowledge")
public class KnowledgeController {

    private final KnowledgeService knowledgeService;

    public KnowledgeController(KnowledgeService knowledgeService) {
        this.knowledgeService = knowledgeService;
    }

    @PostMapping("/documents")
    public ApiResponse<Map<String, String>> upload(@CurrentUser Long userId,
                                                   @RequestParam("file") MultipartFile file) {
        String docId = knowledgeService.uploadDocument(file, userId);
        return ApiResponse.success(Map.of("doc_id", docId));
    }

    @GetMapping("/documents")
    public ApiResponse<List<KbDocument>> list(@CurrentUser Long userId) {
        return ApiResponse.success(knowledgeService.listDocuments(userId));
    }

    @GetMapping("/documents/{docId}")
    public ApiResponse<KbDocument> get(@CurrentUser Long userId, @PathVariable String docId) {
        return ApiResponse.success(knowledgeService.getDocument(docId, userId));
    }

    @DeleteMapping("/documents/{docId}")
    public ApiResponse<Void> delete(@CurrentUser Long userId, @PathVariable String docId) {
        knowledgeService.deleteDocument(docId, userId);
        return ApiResponse.success();
    }
}
