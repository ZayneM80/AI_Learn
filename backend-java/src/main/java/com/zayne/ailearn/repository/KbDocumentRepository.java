package com.zayne.ailearn.repository;

import com.zayne.ailearn.domain.KbDocument;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface KbDocumentRepository extends JpaRepository<KbDocument, Long> {

    Optional<KbDocument> findByDocIdAndUserId(String docId, Long userId);

    List<KbDocument> findByUserIdOrderByCreatedAtDesc(Long userId);

    long countByUserId(Long userId);

    /** 秒传：同一个用户 + 同一个 sha256 → 文件已经上传过，直接复用 storage_path，不再重复存磁盘。 */
    Optional<KbDocument> findByUserIdAndOriginalSha256(Long userId, String originalSha256);

    /** 清理 Job 用：白名单 storage_path 是否存在。 */
    boolean existsByStoragePath(String storagePath);
}
