package com.zayne.ailearn;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Zayne AI 闯关学习 - Java 版后端启动入口
 *
 * <ul>
 *   <li>{@code @EnableAsync}：异步出题 / 文档分块向量化 等耗时操作走独立线程池</li>
 *   <li>{@code @EnableScheduling}：开启定时任务，用于每日凌晨 3:07 的孤儿文件清理（FileCleanupJob）</li>
 *   <li>{@code @ConfigurationPropertiesScan}：自动装配 application.yml 中 app.* 绑定到 {@link com.zayne.ailearn.config.AppProperties}</li>
 * </ul>
 */
@SpringBootApplication
@ConfigurationPropertiesScan
@EnableAsync
@EnableScheduling
public class AiLearnApplication {

    public static void main(String[] args) {
        SpringApplication.run(AiLearnApplication.class, args);
    }
}
