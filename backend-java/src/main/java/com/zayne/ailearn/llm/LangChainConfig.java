package com.zayne.ailearn.llm;

import com.zayne.ailearn.service.search.SearchAgent;
import com.zayne.ailearn.service.search.SearchTools;
import dev.langchain4j.model.chat.ChatLanguageModel;
import dev.langchain4j.service.AiServices;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * LangChain4j 编排配置：把 ChatLanguageModel（由 open-ai starter 自动注入 OpenAiChatModel，
 * 指向 DeepSeek）装配成 AiServices 接口代理。
 */
@Configuration
public class LangChainConfig {

    @Bean
    QuizGenerator quizGenerator(ChatLanguageModel chatLanguageModel) {
        return AiServices.builder(QuizGenerator.class)
                .chatLanguageModel(chatLanguageModel)
                .build();
    }

    @Bean
    ReportGenerator reportGenerator(ChatLanguageModel chatLanguageModel) {
        return AiServices.builder(ReportGenerator.class)
                .chatLanguageModel(chatLanguageModel)
                .build();
    }

    /** 联网搜索 ReAct Agent：注入 SearchTools，模型自主调用工具 */
    @Bean
    SearchAgent searchAgent(ChatLanguageModel chatLanguageModel, SearchTools searchTools) {
        return AiServices.builder(SearchAgent.class)
                .chatLanguageModel(chatLanguageModel)
                .tools(searchTools)
                .build();
    }
}
