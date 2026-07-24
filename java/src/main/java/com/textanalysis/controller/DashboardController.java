package com.textanalysis.controller;

import com.textanalysis.common.Result;
import com.textanalysis.service.DiseaseAnalyticsService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/dashboard")
@RequiredArgsConstructor
public class DashboardController {

    private final DiseaseAnalyticsService diseaseAnalyticsService;

    @GetMapping("/stats")
    public Result<Map<String, Object>> getStats() {
        return Result.ok(diseaseAnalyticsService.getStats());
    }

    @GetMapping("/trend")
    public Result<List<Map<String, Object>>> getTrend(@RequestParam(defaultValue = "week") String range) {
        return Result.ok(diseaseAnalyticsService.getTrendData(range));
    }
}
