package com.zayne.ailearn.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

import java.util.concurrent.Executor;

/**
 * 异步任务线程池配置。
 *
 * <p>用于异步出题等耗时任务，使用 {@link ThreadPoolTaskExecutor} 应对本项目并发量。
 */
@Configuration
public class AsyncConfig {

    /**
     * 出题任务专用线程池：AI 出题耗时长（30~60s，含联网搜索+大模型），
     * 用独立线程池与 HTTP 请求线程池隔离，避免拖垮接口响应。
     */
    @Bean("quizTaskExecutor")
    public Executor quizTaskExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(4);
        executor.setMaxPoolSize(16);
        executor.setQueueCapacity(100);
        executor.setThreadNamePrefix("quiz-task-");
        executor.setWaitForTasksToCompleteOnShutdown(true);
        executor.setAwaitTerminationSeconds(30);
        executor.initialize();
        return executor;
    }
}
