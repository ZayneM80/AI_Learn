package com.zayne.ailearn.llm;

import dev.langchain4j.service.SystemMessage;
import dev.langchain4j.service.UserMessage;
import dev.langchain4j.service.V;

/**
 * 出题编排接口（LangChain4j AiServices）。
 *
 * <p>方法返回 {@link QuizOutput} record，LangChain4j 自动把 DeepSeek 的 JSON 输出映射为结构化对象。
 */
public interface QuizGenerator {

    @SystemMessage("你是一名专业的 AI 学习教练，擅长把任意知识转化为结构化、趣味性的闯关题目。" +
            "必须严格输出结构化 JSON，不要输出任何额外说明、Markdown 代码块或前后缀文字。")
    @UserMessage(fromResource = "prompts/quiz_user.txt")
    QuizOutput generate(@V("userInput") String userInput,
                       @V("questionCount") int questionCount,
                       @V("difficulty") String difficulty,
                       @V("searchContext") String searchContext);
}
