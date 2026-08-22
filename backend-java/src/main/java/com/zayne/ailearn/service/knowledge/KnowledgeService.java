package com.zayne.ailearn.service.knowledge;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.zayne.ailearn.common.exception.KnowledgeBaseException;
import com.zayne.ailearn.config.AppProperties;
import com.zayne.ailearn.domain.KbDocument;
import com.zayne.ailearn.repository.KbDocumentRepository;
import com.zayne.ailearn.service.storage.StorageService;
import dev.langchain4j.data.document.Document;
import dev.langchain4j.data.document.splitter.DocumentSplitters;
import dev.langchain4j.data.document.Metadata;
import dev.langchain4j.data.embedding.Embedding;
import dev.langchain4j.data.segment.TextSegment;
import dev.langchain4j.model.embedding.EmbeddingModel;
import dev.langchain4j.store.embedding.EmbeddingSearchRequest;
import dev.langchain4j.store.embedding.EmbeddingSearchResult;
import dev.langchain4j.store.embedding.EmbeddingStore;
import dev.langchain4j.store.embedding.filter.MetadataFilterBuilder;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * 知识库服务（V3 · 多用户安全版）。
 *
 * <p>相比旧版的核心改进：
 * <ul>
 *   <li>磁盘按用户分桶：./data/users/{uid}/kb/{docId}/original.{ext}，目录归属清晰，注销一键删</li>
 *   <li>SHA-256 秒传：同一个用户上传相同 PDF 10 次 → 第 2 次开始直接复用 storage_path，不重复占磁盘</li>
 *   <li>kb_documents 表三字段入库：storage_path / storage_size_bytes / original_sha256（和数据库严格对齐）</li>
 *   <li>RAG 检索 metadata 过滤同时加 user_id + doc_id：
 *       防止 A 上传《错题本.pdf》，B 搜索时从 A 的 chunk 里出私密题（这是 RAG 多用户项目 99% 会漏的点）</li>
 *   <li>删除文档级联删磁盘目录（含 original + chunks + meta，0 残留）</li>
 * </ul>
 */
@Slf4j
@Service
public class KnowledgeService {

    private final KbDocumentRepository kbDocumentRepository;
    private final DocumentParser documentParser;
    private final AppProperties appProperties;
    private final ObjectMapper objectMapper;
    private final ObjectProvider<EmbeddingModel> embeddingModelProvider;
    private final ObjectProvider<EmbeddingStore<TextSegment>> embeddingStoreProvider;
    private final KnowledgeTaskRunner taskRunner;
    private final StorageService storageService;

    public KnowledgeService(KbDocumentRepository kbDocumentRepository,
                            DocumentParser documentParser,
                            AppProperties appProperties,
                            ObjectMapper objectMapper,
                            ObjectProvider<EmbeddingModel> embeddingModelProvider,
                            ObjectProvider<EmbeddingStore<TextSegment>> embeddingStoreProvider,
                            KnowledgeTaskRunner taskRunner,
                            StorageService storageService) {
        this.kbDocumentRepository = kbDocumentRepository;
        this.documentParser = documentParser;
        this.appProperties = appProperties;
        this.objectMapper = objectMapper;
        this.embeddingModelProvider = embeddingModelProvider;
        this.embeddingStoreProvider = embeddingStoreProvider;
        this.taskRunner = taskRunner;
        this.storageService = storageService;
    }

    @Transactional
    public String uploadDocument(MultipartFile file, Long userId) {
        // 1. 数量上限（防止滥用）
        if (kbDocumentRepository.countByUserId(userId) >= appProperties.getKnowledge().getMaxDocumentsPerUser()) {
            throw new KnowledgeBaseException("已达文档数量上限 " + appProperties.getKnowledge().getMaxDocumentsPerUser());
        }
        if (embeddingModelProvider.getIfAvailable() == null || embeddingStoreProvider.getIfAvailable() == null) {
            throw new KnowledgeBaseException("未配置百炼 API Key，知识库功能不可用");
        }

        // 2. 预处理：校验白名单后缀 + 计算 SHA-256
        StorageService.DocumentUploadPreprocess pre = storageService.preprocessDocument(userId, file);

        // 3. 秒传：(userId, sha256) 库里已经有 → 直接返回旧的 docId，不再重复存磁盘和向量
        var existing = kbDocumentRepository.findByUserIdAndOriginalSha256(userId, pre.sha256());
        if (existing.isPresent()) {
            KbDocument doc = existing.get();
            log.info("kb_hit_second_pass uid={} docId={} sha256={}", userId, doc.getDocId(), pre.sha256());
            return doc.getDocId();
        }

        // 4. 新文档：生成 docId + 落盘到 users/{uid}/kb/{docId}/original.{ext}
        String docId = "doc_" + UUID.randomUUID().toString().replace("-", "").substring(0, 16);
        StorageService.StorageResult sr = storageService.saveDocumentReal(userId, docId, file, pre.ext(), pre.cleanOriginal());
        Path originalPath = storageService.dataRoot().resolve(sr.storagePath().replace('/', File.separatorChar));

        // 5. 数据库行：storagePath / storageSizeBytes / originalSha256 全部写齐
        KbDocument doc = new KbDocument();
        doc.setDocId(docId);
        doc.setUserId(userId);
        doc.setFileName(pre.cleanOriginal() + "." + pre.ext());
        doc.setFileType(pre.ext());
        doc.setFileSize((int) Math.min(pre.sizeBytes(), Integer.MAX_VALUE));
        doc.setStoragePath(sr.storagePath());
        doc.setStorageSizeBytes(sr.sizeBytes());
        doc.setOriginalSha256(pre.sha256());
        doc.setStatus("processing");
        kbDocumentRepository.save(doc);

        // 6. 异步 Runner：解析 + 分块 + 向量化（写向量时会带 user_id + doc_id metadata，检索时一起过滤）
        taskRunner.process(docId, userId, originalPath.toString(), pre.ext());
        return docId;
    }

    public List<KbDocument> listDocuments(Long userId) {
        return kbDocumentRepository.findByUserIdOrderByCreatedAtDesc(userId);
    }

    public KbDocument getDocument(String docId, Long userId) {
        return kbDocumentRepository.findByDocIdAndUserId(docId, userId)
                .orElseThrow(() -> new KnowledgeBaseException("文档不存在"));
    }

    @Transactional
    public void deleteDocument(String docId, Long userId) {
        KbDocument doc = getDocument(docId, userId);
        try {
            // 先尝试根据 docId 直接定位 ./data/users/{uid}/kb/{docId} 整个目录删掉（包括 chunks/meta）
            Path docDir = storageService.userKbDocDir(userId, docId);
            if (Files.exists(docDir)) {
                try (var walk = Files.walk(docDir)) {
                    walk.sorted((a, b) -> b.getNameCount() - a.getNameCount()) // 先子孙后父目录
                            .forEach(p -> {
                                try { Files.deleteIfExists(p); } catch (Exception ignored) {}
                            });
                }
            }
            // 兜底：如果 storage_path 指到了其它地方（比如老数据库迁移过来的），再按 storagePath 删一次
            storageService.deleteByStoragePath(doc.getStoragePath());

            // PgVectorEmbeddingStore 不支持按 metadata 批量删除（旧 LangChain4j 0.35 的限制），
            // 向量残留不会影响安全：因为检索时强制加了 user_id 过滤，残留 chunk 永远不会被其他用户搜出来。
            // 后续升级 LangChain4j 或改用 Milvus 可补一条真正的批量删除。
        } catch (Exception e) {
            log.warn("kb_document_cleanup_failed docId={}", docId, e);
        } finally {
            kbDocumentRepository.delete(doc);
            log.info("document_deleted docId={}", docId);
        }
    }

    /**
     * RAG 检索：在用户自己选择的文档分块里检索相关片段，拼接为出题上下文。
     *
     * <p>★ V3 安全关键（最容易漏的点）：
     * LangChain4j 的 EmbeddingSearchRequest.filter 必须同时包含
     *   user_id == 当前登录用户 AND doc_id == 选中的 docId。
     * 否则 A 用户上传私密错题本，B 用户搜相同主题会从 A 的错题本 chunk 出题目，直接隐私泄露。
     */
    public String retrieveContext(String docId, Long userId, String query) {
        EmbeddingModel model = embeddingModelProvider.getIfAvailable();
        EmbeddingStore<TextSegment> store = embeddingStoreProvider.getIfAvailable();
        if (model == null || store == null) {
            return "";
        }
        KbDocument doc = kbDocumentRepository.findByDocIdAndUserId(docId, userId)
                .orElseThrow(() -> new KnowledgeBaseException("文档不存在"));
        if (!"ready".equals(doc.getStatus())) {
            return "";
        }
        try {
            Embedding queryEmbedding = model.embed(query).content();
            EmbeddingSearchRequest req = EmbeddingSearchRequest.builder()
                    .queryEmbedding(queryEmbedding)
                    .maxResults(appProperties.getKnowledge().getRetrieveTopK())
                    .filter(MetadataFilterBuilder
                            .metadataKey("user_id").isEqualTo(String.valueOf(userId))
                            .and(MetadataFilterBuilder.metadataKey("doc_id").isEqualTo(docId)))
                    .build();
            EmbeddingSearchResult<TextSegment> result = store.search(req);
            return result.matches().stream()
                    .map(m -> m.embedded().text())
                    .collect(Collectors.joining("\n\n"));
        } catch (Exception e) {
            log.warn("rag_retrieve_failed docId={}", docId, e);
            return "";
        }
    }

    /** 解析 + 分块 + 向量化 + 入库（被异步 Runner 调用）。向量 ingestion 必写 user_id/doc_id/file_name metadata */
    public void parseAndEmbed(String docId, Long userId, String filePath, String fileType) {
        KbDocument doc = kbDocumentRepository.findByDocIdAndUserId(docId, userId)
                .orElseThrow(() -> new KnowledgeBaseException("文档不存在"));
        EmbeddingModel model = embeddingModelProvider.getIfAvailable();
        EmbeddingStore<TextSegment> store = embeddingStoreProvider.getIfAvailable();
        if (model == null || store == null) {
            fail(doc, "未配置 Embedding");
            return;
        }
        try {
            String text = documentParser.parse(new File(filePath), fileType);
            Metadata metadata = Metadata.from("doc_id", docId)
                    .put("user_id", String.valueOf(userId))
                    .put("file_name", doc.getFileName());
            Document document = Document.from(text, metadata);
            List<TextSegment> segments = DocumentSplitters.recursive(
                    appProperties.getKnowledge().getChunkSize(),
                    appProperties.getKnowledge().getChunkOverlap()
            ).split(document);

            List<Embedding> embeddings = model.embedAll(segments).content();
            store.addAll(embeddings, segments);

            doc.setStatus("ready");
            doc.setChunkCount(segments.size());
            kbDocumentRepository.save(doc);
            log.info("document_ready docId={} chunks={} uid={}", docId, segments.size(), userId);
        } catch (Exception e) {
            log.error("document_process_failed docId={}", docId, e);
            fail(doc, e.getMessage());
        }
    }

    private void fail(KbDocument doc, String msg) {
        doc.setStatus("failed");
        doc.setErrorMessage(msg == null ? "处理失败" : (msg.length() > 500 ? msg.substring(0, 500) : msg));
        kbDocumentRepository.save(doc);
    }
}
