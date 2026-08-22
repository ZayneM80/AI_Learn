package com.zayne.ailearn.dto.quiz;

import java.util.List;

/** 闯关历史分页列表，序列化为：items/total/page/page_size */
public record QuizHistoryList(
        List<QuizHistoryItem> items,
        Long total,
        Integer page,
        Integer pageSize
) {}
