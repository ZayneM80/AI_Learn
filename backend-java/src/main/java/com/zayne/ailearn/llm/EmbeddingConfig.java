package com.zayne.ailearn.llm;

import com.zayne.ailearn.config.AppProperties;
import dev.langchain4j.data.segment.TextSegment;
import dev.langchain4j.model.embedding.EmbeddingModel;
import dev.langchain4j.model.openai.OpenAiEmbeddingModel;
import dev.langchain4j.store.embedding.EmbeddingStore;
import dev.langchain4j.store.embedding.pgvector.PgVectorEmbeddingStore;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import javax.sql.DataSource;

/**
 * Embedding / 向量库配置（RAG 用）。
 *
 * <p>仅在配置了百炼 API Key 时才创建 bean，避免未配 Key 启动失败。
 * 百炼 text-embedding-v4 走 OpenAI 兼容接口（base-url 指向百炼 compatible-mode）。
 */
@Configuration
public class EmbeddingConfig {

    @Bean
    @ConditionalOnExpression("'${app.dashscope.api-key:}' != ''")
    EmbeddingModel embeddingModel(AppProperties props) {
        return OpenAiEmbeddingModel.builder()
                .baseUrl(props.getDashscope().getBaseUrl())
                .apiKey(props.getDashscope().getApiKey())
                .modelName(props.getDashscope().getEmbeddingModel())
                .build();
    }

    @Bean
    @ConditionalOnBean(EmbeddingModel.class)
    EmbeddingStore<TextSegment> embeddingStore(DataSource dataSource) {
        // 百炼 text-embedding-v4 默认输出 1024 维
        return PgVectorEmbeddingStore.datasourceBuilder()
                .datasource(dataSource)
                .table("embeddings")
                .dimension(1024)
                .build();
    }
}
