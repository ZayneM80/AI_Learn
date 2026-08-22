package com.zayne.ailearn.llm;

import com.zayne.ailearn.dto.quiz.ReportData;
import dev.langchain4j.service.SystemMessage;
import dev.langchain4j.service.UserMessage;
import dev.langchain4j.service.V;

/**
 * 报告编排接口（LangChain4j AiServices）。
 * 返回 {@link ReportData} record，自动映射模型 JSON 输出。
 */
public interface ReportGenerator {

    @SystemMessage("你是一名学习复盘教练，擅长基于用户答题情况生成结构化、有针对性的复盘报告。" +
            "必须严格输出结构化 JSON，不要输出额外说明或 Markdown。")
    @UserMessage(fromResource = "prompts/report_user.txt")
    ReportData generate(@V("topic") String topic,
                        @V("quizJson") String quizJson,
                        @V("answerRecords") String answerRecords,
                        @V("scoreSummary") String scoreSummary);
}
