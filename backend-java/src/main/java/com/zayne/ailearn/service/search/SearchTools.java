package com.zayne.ailearn.service.search;

import com.zayne.ailearn.config.AppProperties;
import dev.langchain4j.agent.tool.Tool;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.net.http.HttpClient;
import java.time.Duration;
import java.util.List;
import java.util.Map;

/**
 * 联网搜索工具集 —— 阿里云百炼搜索（国内直连，无需梯子）。
 *
 * <p>通过百炼 qwen-turbo/qwen-plus 的 enable_search 插件实现联网搜索，
 * 返回带摘要和参考来源的结构化结果，供出题时注入参考资料。
 *
 * <p>LangChain4j {@code @Tool} 注解的方法会被 ReAct Agent 自主调用（模型决定调哪个/调几次）。
 */
@Slf4j
@Component
public class SearchTools {

    private final RestClient dashscopeClient;
    private final AppProperties appProperties;

    public SearchTools(RestClient.Builder builder, AppProperties appProperties) {
        this.appProperties = appProperties;

        HttpClient httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .build();

        JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory(httpClient);
        factory.setReadTimeout(Duration.ofSeconds(90));

        String baseUrl = appProperties.getDashscope().getBaseUrl();
        this.dashscopeClient = builder
                .baseUrl(baseUrl)
                .requestFactory(factory)
                .build();
    }

    private String dashscopeKey() {
        return appProperties.getDashscope().getApiKey();
    }

    // ==================== @Tool 方法（供 ReAct Agent 自主调用） ====================

    @Tool("轻量搜索，返回最多10条结果摘要，适合首轮广泛搜索")
    public String searchBasic(String query) {
        return searchViaDashScope(query, false);
    }

    @Tool("深度搜索，返回最多10条结果完整内容，适合深入了解专业主题")
    public String searchDeep(String query) {
        return searchViaDashScope(query, true);
    }

    @Tool("从指定URL提取页面完整内容，用户输入含网址时使用")
    public String extract(String url) {
        // 百炼无 URL 提取能力，返回友好提示
        return "暂不支持 URL 提取，请直接搜索相关关键词";
    }

    // ==================== 百炼搜索核心逻辑 ====================

    @SuppressWarnings("unchecked")
    private String searchViaDashScope(String query, boolean deep) {
        try {
            String model = deep ? "qwen-plus" : "qwen-turbo";
            Map<String, Object> body = Map.of(
                    "model", model,
                    "messages", List.of(Map.of(
                            "role", "user",
                            "content", "请搜索以下问题并给出最新的详细答案，附上参考来源：" + query
                    )),
                    "enable_search", true
            );
            Map<?, ?> resp = dashscopeClient.post()
                    .uri("/chat/completions")
                    .header("Authorization", "Bearer " + dashscopeKey())
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(body)
                    .retrieve()
                    .body(Map.class);
            return formatDashScopeResp(resp, query);
        } catch (Exception e) {
            log.warn("dashscope_search_failed query={}", query, e);
            return "搜索失败：" + e.getMessage();
        }
    }

    @SuppressWarnings("unchecked")
    private String formatDashScopeResp(Map<?, ?> resp, String query) {
        if (resp == null) {
            return "无搜索结果";
        }
        Object choices = resp.get("choices");
        if (choices == null) {
            return "无搜索结果";
        }
        List<Map<String, Object>> choiceList = (List<Map<String, Object>>) choices;
        if (choiceList.isEmpty()) {
            return "无搜索结果";
        }
        Map<String, Object> message = (Map<String, Object>) choiceList.get(0).get("message");
        if (message == null) {
            return "无搜索结果";
        }
        String content = String.valueOf(message.getOrDefault("content", ""));
        if (content.isBlank()) {
            return "无搜索结果";
        }
        return "【搜索结果】关于「" + query + "」的搜索内容：\n" + content;
    }
}