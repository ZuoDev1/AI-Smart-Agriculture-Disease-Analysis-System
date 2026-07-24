package com.textanalysis.service;

import com.textanalysis.entity.DiseaseRecord;
import com.textanalysis.mapper.DiseaseRecordMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class DiseaseAnalyticsService {
    private static final double LOW_CONFIDENCE_THRESHOLD = 0.65;

    private final DiseaseRecordMapper diseaseRecordMapper;

    public Map<String, Object> getStats() {
        int total = diseaseRecordMapper.countAll();
        int healthy = diseaseRecordMapper.countHealthy();
        int diseased = Math.max(total - healthy, 0);
        Double avgConfidence = diseaseRecordMapper.averageConfidence();
        List<Map<String, Object>> diseaseDistribution = diseaseRecordMapper.countByDisease(10);
        List<DiseaseRecord> recentRecords = diseaseRecordMapper.findRecent(0, 10);
        List<DiseaseRecord> lowConfidenceRecords = diseaseRecordMapper.findLowConfidence(LOW_CONFIDENCE_THRESHOLD, 10);

        Map<String, Object> stats = new HashMap<>();
        stats.put("totalRecords", total);
        stats.put("healthyCount", healthy);
        stats.put("diseasedCount", diseased);
        stats.put("healthyRate", total == 0 ? 0.0 : healthy * 1.0 / total);
        stats.put("diseaseRate", total == 0 ? 0.0 : diseased * 1.0 / total);
        stats.put("avgConfidence", avgConfidence == null ? 0.0 : avgConfidence);
        stats.put("diseaseDistribution", diseaseDistribution);
        stats.put("recentRecords", recentRecords);
        stats.put("lowConfidenceRecords", lowConfidenceRecords);
        stats.put("lowConfidenceThreshold", LOW_CONFIDENCE_THRESHOLD);
        stats.put("diseaseDistributionForChart", diseaseDistribution);
        stats.put("healthDistribution", List.of(
                Map.of("name", "健康样本", "value", healthy),
                Map.of("name", "疑似病害", "value", diseased)
        ));
        stats.put("topDiseases", diseaseDistribution);
        return stats;
    }

    public List<Map<String, Object>> getTrendData(String range) {
        return switch (range) {
            case "day" -> diseaseRecordMapper.countByHour();
            case "month" -> diseaseRecordMapper.countByDate(30);
            default -> diseaseRecordMapper.countByDate(7);
        };
    }
}
