package com.zayne.ailearn.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * 应用业务配置绑定，对应 {@code application.yml} 的 {@code app.*} 块。
 */
@Data
@ConfigurationProperties(prefix = "app")
public class AppProperties {

    private final DeepSeek deepseek = new DeepSeek();
    private final WebSearch webSearch = new WebSearch();
    private final DashScope dashscope = new DashScope();
    private final Knowledge knowledge = new Knowledge();
    private final Jwt jwt = new Jwt();
    private final UploadLimits upload = new UploadLimits();

    /**
     * 数据文件根目录（所有用户头像/知识库文档/清理日志都挂在这下面）。
     * 绝对不要直接写死 ./data/uploads/avatars（旧实现），统一走 dataRoot + StorageService 分桶。
     * 线上部署建议把这个目录软链接到 /mnt/zayne-data 独立云硬盘上，方便扩容/快照。
     */
    private String dataRoot = "./data";

    /** 单个用户头像上传的字节上限（默认 5MB，null = 用默认） */
    private Long uploadMaxAvatarBytes = 5L * 1024 * 1024;

    /** 孤儿文件清理 Job：只清理多少天前的新文件，防止和正在上传的并发冲突（默认 7 天） */
    private int cleanupOrphanDays = 7;

    @Data
    public static class UploadLimits {
        /** 单请求 multipart 总体积（spring.servlet.multipart.max-request-size 的 app 侧镜像） */
        private long maxRequestSizeMb = 20;
        /** 单文件体积（spring.servlet.multipart.max-file-size 的 app 侧镜像） */
        private long maxFileSizeMb = 20;
    }

    @Data
    public static class DeepSeek {
        private String apiKey = "sk-xxx";
        private String baseUrl = "https://api.deepseek.com";
        private String model = "deepseek-chat";
    }

    @Data
    public static class WebSearch {
        private boolean enable = false;
        private int timeoutSeconds = 120;
    }

    @Data
    public static class DashScope {
        private String apiKey = "";
        private String embeddingModel = "text-embedding-v4";
        private String baseUrl = "https://dashscope.aliyuncs.com/compatible-mode/v1";
    }

    @Data
    public static class Knowledge {
        /** ⚠️ 保留旧字段，兼容旧配置，但 V3 以后 StorageService 实际用的是 app.dataRoot + users/{uid}/kb */
        @Deprecated
        private String uploadDir = "./data/uploads";
        private int maxDocumentsPerUser = 10;
        /** 文档单文件大小（MB），超过直接拒绝上传 */
        private int maxFileSizeMb = 20;
        private int chunkSize = 1000;
        private int chunkOverlap = 150;
        private int retrieveTopK = 4;
    }

    @Data
    public static class Jwt {
        private String secret = "change-me-in-production-please-use-a-long-random-string";
        private int expireMinutes = 43200;
    }
}
