package com.zayne.ailearn.service.search;

import dev.langchain4j.service.SystemMessage;
import dev.langchain4j.service.UserMessage;

/**
 * 联网搜索 ReAct Agent 接口（LangChain4j AiServices）。
 *
 * <p>模型自主决定调用 {@link SearchTools} 中的
 * {@code @Tool} 方法（searchBasic / searchDeep / extract），可多轮搜索后输出整理后的参考资料。
 */
public interface SearchAgent {

    @SystemMessage("你是知识获取助手。根据用户想学的主题，决定调用搜索工具（searchBasic / searchDeep / extract）获取最新知识，" +
            "可以多次调用（先广泛搜索，再针对关键点深搜）。最后把搜索到的内容整理成结构化、简洁的参考资料文本输出，用于后续出题。" +
            "不要寒暄，不要输出与学习主题无关的内容。")
    String fetchKnowledge(@UserMessage String userInput);
}
