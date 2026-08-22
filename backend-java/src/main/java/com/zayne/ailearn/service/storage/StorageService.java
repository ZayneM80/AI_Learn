package com.zayne.ailearn.service.storage;

import com.zayne.ailearn.common.exception.BusinessException;
import com.zayne.ailearn.config.AppProperties;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.DigestInputStream;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.HexFormat;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

/**
 * 多用户分桶文件存储服务（V3 · 多用户隔离存储底座）。
 *
 * <p>磁盘目录规范（和 docs/多用户隔离与文件存储方案.md 完全一致）：
 * <pre>
 * ./data/users/{uid}/avatars/{yyyyMMdd}_{短uuid}_{原始文件名}  ← 用户自定义头像
 * ./data/users/{uid}/kb/{docId}/original.{ext}                ← 原始知识库文档
 * ./data/users/{uid}/kb/{docId}/chunks.jsonl                  ← 分块结果（可选）
 * ./data/users/{uid}/kb/{docId}/meta.json                     ← 文件 hash/分块参数（可选）
 * </pre>
 *
 * <p>特点：
 * <ul>
 *   <li>按用户分桶：每个用户独立目录，注销时 rm -rf users/{uid} 一键清理 0 残留</li>
 *   <li>分桶 inode 少：1000 用户 × 100 文档平均每个目录 100 文件，EXT4/NTFS 秒级查询</li>
 *   <li>SHA-256 秒传：同一个用户重复上传同一个 PDF → 数据库有 hash 就复用 storage_path，不再重复存磁盘</li>
 *   <li>白名单后缀 + 真实 MIME 头校验：防止 .php.png 双后缀 webshell</li>
 *   <li>文件名清洗：绝对禁止 ../ 路径穿越；所有文件名必须是合法的「字母 + 数字 + _ - .」</li>
 * </ul>
 */
@Slf4j
@Service
public class StorageService {

    /** 头像允许后缀（白名单，大小写不敏感） */
    public static final Set<String> AVATAR_EXTS = Set.of("jpg", "jpeg", "png", "gif", "webp", "bmp");

    /** 文档允许后缀（白名单，与 DocumentParser 的能力严格对齐，不支持的直接拒绝，防止上传 .exe .zip 乱占空间） */
    public static final Set<String> DOCUMENT_EXTS = Set.of("pdf", "doc", "docx", "txt", "md", "ppt", "pptx", "xls", "xlsx");

    private static final Set<String> AVATAR_MAGIC_PREFIXES = Set.of(
            "ffd8ff",    // JPEG/JPG
            "89504e47",  // PNG
            "47494638",  // GIF
            "52494646",  // WEBP（RIFF....WEBP）
            "424d"       // BMP
    );

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyyMMdd");
    private static final int CLEAN_NAME_MAX_LEN = 120;

    private final AppProperties appProperties;

    public StorageService(AppProperties appProperties) {
        this.appProperties = appProperties;
    }

    // --------------------------------------------------------------------------------
    // 对外公开方法
    // --------------------------------------------------------------------------------

    /**
     * 保存头像到 ./data/users/{uid}/avatars/ 分桶路径。
     *
     * @return StorageResult（相对 data 根目录的 storagePath + 对外访问的 URL）
     */
    public StorageResult saveAvatar(Long userId, MultipartFile file) {
        validateAvatar(file);
        String original = cleanFileName(file.getOriginalFilename());
        String ext = extractExt(original);
        String date = LocalDate.now().format(DATE_FMT);
        String uuid = UUID.randomUUID().toString().replace("-", "").substring(0, 20);
        String cleanOriginal = truncate(original.replace('.' + ext, ""));
        String fileName = date + "_" + uuid + "_" + cleanOriginal + "." + ext;

        Path dir = userAvatarDir(userId);
        try {
            Files.createDirectories(dir);
            Path target = dir.resolve(fileName);
            file.transferTo(target.toFile());
            String storagePath = relativePath(target);
            String url = "/uploads/users/" + userId + "/avatars/" + fileName;
            return new StorageResult(storagePath, url, Files.size(target));
        } catch (IOException e) {
            log.error("avatar_save_failed uid={}", userId, e);
            throw new BusinessException(5001, 500, "头像保存失败: " + e.getMessage());
        }
    }

    /**
     * 保存知识库文档：
     *   ① 先算 SHA-256；
     *   ② 调用方去查 findByUserIdAndOriginalSha256 秒传命中没；
     *   ③ 命中直接返回「旧 storagePath」；没命中才真的落盘。
     */
    public DocumentUploadPreprocess preprocessDocument(Long userId, MultipartFile file) {
        validateDocument(file);
        String original = cleanFileName(file.getOriginalFilename());
        String ext = extractExt(original);
        String sha256;
        try {
            sha256 = calcSha256(file);
        } catch (IOException | NoSuchAlgorithmException e) {
            log.error("doc_hash_failed uid={}", userId, e);
            throw new BusinessException(5002, 500, "文档校验失败: " + e.getMessage());
        }
        return new DocumentUploadPreprocess(original, ext, sha256, file.getSize());
    }

    /**
     * 真正落盘文档到 users/{uid}/kb/{docId}/original.{ext}（没命中秒传时调用）。
     */
    public StorageResult saveDocumentReal(Long userId, String docId, MultipartFile file, String ext, String originalClean) {
        Path kbDir = userKbDocDir(userId, docId);
        try {
            Files.createDirectories(kbDir);
            Path target = kbDir.resolve("original." + ext);
            file.transferTo(target.toFile());
            String storagePath = relativePath(target);
            // 文档文件本身不提供公开静态访问 URL（因为是用户私密文档），
            // 需要预览的话走 KnowledgeController 单独的鉴权接口，不要走 /uploads 静态映射。
            String url = "";
            return new StorageResult(storagePath, url, Files.size(target));
        } catch (IOException e) {
            log.error("doc_save_failed uid={} docId={}", userId, docId, e);
            throw new BusinessException(5003, 500, "文档保存失败: " + e.getMessage());
        }
    }

    /**
     * 物理删除文件（服务层事务里先删 DB 行，再调这里删磁盘，顺序注意别反）。
     * 对于 kb 文档目录（users/1/kb/doc_abc/）：传入 storagePath = original 的路径即可，
     * 我们会自动删整个 docId 目录（包含 chunks/meta 残留）。
     */
    public void deleteByStoragePath(String storagePath) {
        if (storagePath == null || storagePath.isBlank()) return;
        try {
            Path target = dataRoot().resolve(storagePath).normalize();
            if (!Files.exists(target)) return;
            // 防路径穿越：必须在 dataRoot 下面
            if (!target.startsWith(dataRoot())) {
                log.warn("storage_path_traversal_blocked path={}", storagePath);
                return;
            }
            // 若是 kb/docId 目录下的 original → 直接删整个 docId 父目录
            Path kbRoot = dataRoot().resolve("users").resolve("any").resolve("kb").normalize();
            if (target.toString().contains("\\kb\\") || target.toString().contains("/kb/")) {
                Path parent = target.getParent();  // doc_abc
                if (parent != null && parent.getFileName() != null
                        && parent.getFileName().toString().startsWith("doc_")) {
                    deleteRecursive(parent);
                    return;
                }
            }
            deleteRecursive(target);
        } catch (IOException e) {
            log.error("storage_delete_failed path={}", storagePath, e);
        }
    }

    /**
     * @return data 目录的绝对根（./data 解析成绝对路径）
     */
    public Path dataRoot() {
        String raw = appProperties.getDataRoot();
        if (raw == null || raw.isBlank()) raw = "./data";
        return Paths.get(raw).toAbsolutePath().normalize();
    }

    public Path userAvatarDir(Long userId) {
        return dataRoot().resolve("users").resolve(String.valueOf(userId)).resolve("avatars");
    }

    public Path userKbDocDir(Long userId, String docId) {
        return dataRoot().resolve("users").resolve(String.valueOf(userId)).resolve("kb").resolve(cleanDocId(docId));
    }

    // --------------------------------------------------------------------------------
    // 校验工具
    // --------------------------------------------------------------------------------

    private void validateAvatar(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException(4001, 400, "请选择要上传的图片");
        }
        long max = appProperties.getUploadMaxAvatarBytes() == null
                ? 5L * 1024 * 1024 : appProperties.getUploadMaxAvatarBytes();
        if (file.getSize() > max) {
            throw new BusinessException(4002, 400, "图片过大，上限 " + (max / 1024 / 1024) + "MB");
        }
        String ext = extractExt(cleanFileName(file.getOriginalFilename()));
        if (!AVATAR_EXTS.contains(ext)) {
            throw new BusinessException(4003, 400, "不支持的图片类型，仅支持 " + AVATAR_EXTS);
        }
        // 真实字节头校验：拒绝 .php 改成 .png 的双后缀 webshell
        try (InputStream in = file.getInputStream()) {
            byte[] head = in.readNBytes(8);
            String hex = HexFormat.of().formatHex(head).toLowerCase(Locale.ROOT);
            boolean ok = AVATAR_MAGIC_PREFIXES.stream().anyMatch(hex::startsWith);
            if (!ok) {
                throw new BusinessException(4004, 400, "图片文件头不合法，请上传真实的图片");
            }
        } catch (IOException e) {
            throw new BusinessException(4004, 400, "图片读取失败");
        }
    }

    private void validateDocument(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException(4101, 400, "请选择要上传的文档");
        }
        long max = appProperties.getKnowledge().getMaxFileSizeMb() * 1024L * 1024L;
        if (file.getSize() > max) {
            throw new BusinessException(4102, 400, "文档过大，上限 " + (max / 1024 / 1024) + "MB");
        }
        String ext = extractExt(cleanFileName(file.getOriginalFilename()));
        if (!DOCUMENT_EXTS.contains(ext)) {
            throw new BusinessException(4103, 400, "不支持的文档类型，仅支持 " + DOCUMENT_EXTS);
        }
    }

    static String extractExt(String name) {
        if (name == null || !name.contains(".")) return "";
        return name.substring(name.lastIndexOf('.') + 1).toLowerCase(Locale.ROOT);
    }

    /** 文件名清洗：禁止路径穿越，允许字符少 */
    static String cleanFileName(String name) {
        if (name == null) return "unnamed";
        String s = name.replace('\\', '/');
        int idx = s.lastIndexOf('/');
        if (idx >= 0) s = s.substring(idx + 1);
        s = s.replaceAll("[^A-Za-z0-9_.\\-\\u4e00-\\u9fa5]", "_");  // 中文字符也允许（用户的文件名可能是中文）
        return truncate(s);
    }

    private static String truncate(String s) {
        if (s == null) return "unnamed";
        if (s.length() <= CLEAN_NAME_MAX_LEN) return s;
        return s.substring(0, CLEAN_NAME_MAX_LEN);
    }

    private static String cleanDocId(String docId) {
        if (docId == null) return "doc_unknown";
        return docId.replaceAll("[^A-Za-z0-9_\\-]", "_");
    }

    private String relativePath(Path absoluteTarget) {
        Path root = dataRoot();
        String rel = root.relativize(absoluteTarget.normalize()).toString();
        // 统一 Windows → Linux 分隔符（给 JPA 入库存字符串时不因为 \\ 将来 Linux 部署找不到文件）
        return rel.replace('\\', '/');
    }

    /** SHA-256，边读边算（不把文件全塞内存，支持 20MB 大文件） */
    private static String calcSha256(MultipartFile file) throws IOException, NoSuchAlgorithmException {
        MessageDigest md = MessageDigest.getInstance("SHA-256");
        try (DigestInputStream in = new DigestInputStream(file.getInputStream(), md)) {
            byte[] buf = new byte[8192];
            while (in.read(buf) != -1) { /* 空读，DigestInputStream 会自动喂给 md */ }
        }
        return HexFormat.of().formatHex(md.digest());
    }

    private static void deleteRecursive(Path p) throws IOException {
        if (Files.isDirectory(p)) {
            try (var list = Files.list(p)) {
                var iter = list.iterator();
                while (iter.hasNext()) {
                    deleteRecursive(iter.next());
                }
            }
        }
        Files.deleteIfExists(p);
    }

    // --------------------------------------------------------------------------------
    // 对内 DTO
    // --------------------------------------------------------------------------------

    /** 文件落盘结果：相对路径（入库）+ 对外访问 URL + 文件字节数 */
    public record StorageResult(String storagePath, String accessUrl, long sizeBytes) {}

    /** 文档上传预处理结果：cleanName + ext + sha256（调用方先去数据库秒传比对，决定要不要真落盘） */
    public record DocumentUploadPreprocess(String cleanOriginal, String ext, String sha256, long sizeBytes) {}
}