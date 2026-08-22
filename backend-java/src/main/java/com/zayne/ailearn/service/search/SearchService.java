package com.zayne.ailearn.service.search;

import com.zayne.ailearn.config.AppProperties;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

/**
 * 联网搜索服务 —— 阿里云百炼搜索（国内直连，无需梯子）。
 *
 * <p>调用 {@link SearchAgent}（ReAct Agent）获取参考资料；带超时控制与降级：
 * <ul>
 *   <li>未开启 / 无百炼 API Key → 返回空串</li>
 *   <li>超时或异常 → 返回空串，不影响出题主流程</li>
 * </ul>
 */
@Slf4j
@Service
public class SearchService {

    private final SearchAgent searchAgent;
    private final AppProperties appProperties;

    public SearchService(SearchAgent searchAgent, AppProperties appProperties) {
        this.searchAgent = searchAgent;
        this.appProperties = appProperties;
    }

    public String fetchKnowledge(String userInput) {
        // 检查开关
        AppProperties.WebSearch webSearch = appProperties.getWebSearch();
        if (!webSearch.isEnable()) {
            return "";
        }
        // 检查百炼 Key（国内直连，无需梯子）
        String dashscopeKey = appProperties.getDashscope().getApiKey();
        if (dashscopeKey == null || dashscopeKey.isBlank()) {
            return "";
        }
        try {
            return CompletableFuture
                    .supplyAsync(() -> searchAgent.fetchKnowledge(userInput))
                    .orTimeout(180, TimeUnit.SECONDS)
                    .exceptionally(e -> {
                        log.warn("search_timeout_or_failed input={}", userInput, e);
                        return "";
                    })
                    .join();
        } catch (Exception e) {
            log.warn("search_failed input={}", userInput, e);
            return "";
        }
    }
}
