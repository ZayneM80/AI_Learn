package com.zayne.ailearn.api.v1;

import com.zayne.ailearn.common.ApiResponse;
import com.zayne.ailearn.dto.quiz.ReportData;
import com.zayne.ailearn.dto.quiz.ReportRequest;
import com.zayne.ailearn.security.CurrentUser;
import com.zayne.ailearn.service.ReportService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

/**
 * 复盘报告接口。
 */
@Tag(name = "report")
@RestController
@RequestMapping("/api/v1/report")
public class ReportController {

    private final ReportService reportService;

    public ReportController(ReportService reportService) {
        this.reportService = reportService;
    }

    @PostMapping("/generate")
    public ApiResponse<ReportData> generate(@Valid @RequestBody ReportRequest req,
                                          @CurrentUser Long userId) {
        return ApiResponse.success(reportService.generate(req, userId));
    }
}