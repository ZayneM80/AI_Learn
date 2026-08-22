package com.zayne.ailearn.service.storage;

import com.zayne.ailearn.config.AppProperties;
import com.zayne.ailearn.repository.KbDocumentRepository;
import com.zayne.ailearn.repository.UserRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.BasicFileAttributes;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

/**
 * 每日凌晨 3 点：清理孤儿文件（上传 processing 失败、用户删了文档没删磁盘、用户换头像后没删旧头像文件）。
 *
 * <p>为什么必须要有这个？
 * 没有清理机制的话，1000 用户每个月上传 10 个文档 + 换 5 次头像 → 1 年磁盘大概多出来 30~50GB 死文件。
 * 云服务器磁盘扩容要钱，而且文件太多备份也慢。
 *
 * <p>清理逻辑（严格两步，先建白名单再删，绝对不误删）：
 * <ol>
 *   <li>先从数据库拉两份白名单：
 *     <ul>
 *       <li>A = users.avatar_url 里合法的「/uploads/users/{uid}/avatars/xxx」路径集合 → 反解出相对 storagePath</li>
 *       <li>B = kb_documents.storage_path 非空集合（存在的就是活着的文档）</li>
 *     </ul>
 *   </li>
 *   <li>扫 ./data/users/* 两层目录（avatars/*、kb/* / original.*）：
 *     <ul>
 *       <li>若不在 A ∪ B 白名单里</li>
 *       <li>并且最后修改时间距今 ≥ cleanupOrphanDays（默认 7 天，防止刚上传的 processing 事务未提交被误删）</li>
 *     </ul>
 *     → 才允许删
 *   </li>
 * </ol>
 *
 * <p>日志写在 ./logs/file-cleanup-yyyy-MM-dd.log，方便每周一你翻一下「这周清了多少 MB 孤儿文件」。
 */
@Slf4j
@Service
public class FileCleanupJob {

    private final AppProperties appProperties;
    private final UserRepository userRepository;
    private final KbDocumentRepository kbDocumentRepository;

    public FileCleanupJob(AppProperties appProperties,
                          UserRepository userRepository,
                          KbDocumentRepository kbDocumentRepository) {
        this.appProperties = appProperties;
        this.userRepository = userRepository;
        this.kbDocumentRepository = kbDocumentRepository;
    }

    /**
     * 凌晨 3:07 跑（避开整点 3:00 大家都在跑的 cron，避免数据库锁竞争）。
     * 可以通过环境变量 APP_CLEANUP_CRON 覆盖默认值。
     */
    @Scheduled(cron = "${app.cleanup.cron:0 7 3 * * ?}")
    public synchronized void runCleanup() {
        Instant start = Instant.now();
        Set<String> whitelist = new HashSet<>();

        // 1. 用户头像白名单：合法 URL → 反解到相对 dataRoot 的 storagePath
        userRepository.findAll().forEach(u -> {
            String url = u.getAvatarUrl();
            if (url == null || url.isBlank()) return;
            if (url.startsWith("/uploads/users/")) {
                // /uploads/users/1/avatars/20260822_xxx.png  →  相对路径 = users/1/avatars/20260822_xxx.png
                String rel = url.substring("/uploads/".length());
                whitelist.add(rel.replace('\\', '/'));
            }
        });

        // 2. 文档 storage_path 白名单（绝对路径 or 相对路径都统一存相对路径格式，入库时 StorageService 已经帮我们写的是相对路径）
        kbDocumentRepository.findAll().forEach(d -> {
            if (d.getStoragePath() == null || d.getStoragePath().isBlank()) return;
            whitelist.add(d.getStoragePath().replace('\\', '/'));
        });

        List<CleanupItem> deleted = new ArrayList<>();
        Path dataRoot = rootDir();
        Instant orphanThreshold = start.minus(Duration.ofDays(
                Math.max(1, appProperties.getCleanupOrphanDays())));

        try {
            Files.createDirectories(dataRoot.resolve("users"));
        } catch (IOException e) {
            log.error("cleanup_init_failed", e);
            return;
        }

        // 3. 扫用户目录下所有文件
        try (Stream<Path> walk = Files.walk(dataRoot.resolve("users"), 8)) {
            List<Path> files = walk.filter(Files::isRegularFile).toList();
            for (Path f : files) {
                try {
                    Path relP = dataRoot.relativize(f.normalize());
                    String rel = relP.toString().replace('\\', '/');
                    BasicFileAttributes attrs = Files.readAttributes(f, BasicFileAttributes.class);
                    Instant lastMod = attrs.lastModifiedTime().toInstant();
                    if (whitelist.contains(rel)) continue;
                    if (lastMod.isAfter(orphanThreshold)) continue;  // 太新不删
                    // 额外保险：路径必须在 users/<数字uid>/ 下面，防止有人改 dataRoot 到根目录把系统文件误删
                    if (!rel.startsWith("users/")) continue;
                    String afterUsers = rel.substring("users/".length());
                    int firstSlash = afterUsers.indexOf('/');
                    if (firstSlash <= 0) continue;
                    String uidStr = afterUsers.substring(0, firstSlash);
                    if (!uidStr.chars().allMatch(Character::isDigit)) continue;

                    Files.deleteIfExists(f);
                    deleted.add(new CleanupItem(rel, attrs.size(), lastMod));
                } catch (IOException e) {
                    log.warn("cleanup_one_failed file={}", f, e);
                }
            }
        } catch (IOException e) {
            log.error("cleanup_walk_failed", e);
        }

        // 4. 空目录清理（users/*/kb/doc_xxx 被删光后剩的空文件夹），2 次扫：从深到浅
        cleanupEmptyDirs(dataRoot.resolve("users"));

        // 5. 写日志文件（logs/file-cleanup-yyyy-MM-dd.log）
        long totalBytes = deleted.stream().mapToLong(CleanupItem::bytes).sum();
        try {
            Path logsDir = dataRoot.getParent().resolve("logs");
            Files.createDirectories(logsDir);
            String today = java.time.LocalDate.now().toString();
            Path logFile = logsDir.resolve("file-cleanup-" + today + ".log");
            String content = String.format(
                    "[%s] Cleanup finished in %d ms · deleted %d files · freed %.2f MB%n  whitelist_size=%d%n%s",
                    start,
                    Duration.between(start, Instant.now()).toMillis(),
                    deleted.size(),
                    totalBytes / 1024.0 / 1024.0,
                    whitelist.size(),
                    deleted.stream().limit(500)
                            .map(c -> String.format("  - %s (%.2f KB, last_modified=%s)",
                                    c.path(), c.bytes() / 1024.0, c.lastModified()))
                            .collect(java.util.stream.Collectors.joining("\n", "", "\n"))
            );
            Files.writeString(logFile, content);
        } catch (IOException e) {
            // 没写进日志也没关系，stdout 有
            log.info("cleanup_log_write_failed", e);
        }

        log.info("cleanup_done files={} freedMB={} whitelist={}",
                deleted.size(), String.format("%.2f", totalBytes / 1024.0 / 1024.0), whitelist.size());
    }

    private Path rootDir() {
        String raw = appProperties.getDataRoot();
        if (raw == null || raw.isBlank()) raw = "./data";
        return java.nio.file.Paths.get(raw).toAbsolutePath().normalize();
    }

    private static void cleanupEmptyDirs(Path start) {
        try (var list = Files.list(start)) {
            List<Path> subs = list.toList();
            for (Path sub : subs) {
                if (Files.isDirectory(sub)) {
                    cleanupEmptyDirs(sub);   // 先递归处理子（更深的目录先删空）
                    try (var c = Files.list(sub)) {
                        if (c.findAny().isEmpty()) {
                            Files.deleteIfExists(sub);
                        }
                    }
                }
            }
        } catch (IOException ignored) {
            // 列目录失败就跳过
        }
    }

    private record CleanupItem(String path, long bytes, Instant lastModified) {}
}
