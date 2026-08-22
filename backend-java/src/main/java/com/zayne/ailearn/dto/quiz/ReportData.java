package com.zayne.ailearn.dto.quiz;

import java.util.List;

/** 复盘报告数据，序列化为：accuracy/mastered_points/weak_points/three_line_summary/advice/share_quote */
public record ReportData(
        Integer accuracy,
        List<String> masteredPoints,
        List<String> weakPoints,
        List<String> threeLineSummary,
        List<String> advice,
        String shareQuote
) {}
