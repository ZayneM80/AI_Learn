package com.zayne.ailearn.security;

import java.util.List;

/**
 * 敏感词过滤。
 *
 * <p>MVP 阶段用关键词列表。
 */
public final class ContentFilter {

    private static final List<String> BLOCKED_KEYWORDS = List.of(
            "暴力", "色情", "赌博", "毒品", "自杀", "恐怖",
            "炸弹", "爆炸", "入侵", "黑客攻击", "武器"
    );

    private ContentFilter() {}

    /** 返回 true 表示安全，false 表示命中敏感词 */
    public static boolean isSafe(String text) {
        if (text == null || text.isBlank()) {
            return true;
        }
        String lower = text.toLowerCase();
        return BLOCKED_KEYWORDS.stream().noneMatch(lower::contains);
    }
}
