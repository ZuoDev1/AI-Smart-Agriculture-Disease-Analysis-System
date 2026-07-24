package com.textanalysis.service;

import com.textanalysis.entity.SentimentAlert;
import com.textanalysis.mapper.DiseaseRecordMapper;
import com.textanalysis.mapper.SentimentAlertMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class AlertService {

    private final SentimentAlertMapper alertMapper;
    private final DiseaseRecordMapper diseaseRecordMapper;
    private final WebSocketPushService pushService;

    public void checkAndGenerateAlerts() {
        int total = diseaseRecordMapper.countAll();
        if (total == 0) {
            return;
        }

        int healthy = diseaseRecordMapper.countHealthy();
        int diseased = Math.max(total - healthy, 0);
        double diseaseRatio = total == 0 ? 0.0 : diseased * 1.0 / total;
        List<Map<String, Object>> diseaseDist = diseaseRecordMapper.countByDisease(10);
        List<?> lowConfidence = diseaseRecordMapper.findLowConfidence(0.65, 10);

        if (diseaseRatio >= 0.4 && diseased >= 3) {
            createAlert("disease_ratio", "病害占比预警",
                    String.format("最近识别中疑似病害占比 %.1f%%（%d/%d 次），建议加强田间巡查与样本复核。",
                            diseaseRatio * 100, diseased, total),
                    diseaseRatio >= 0.6 ? "danger" : "warning");
        }

        if (!lowConfidence.isEmpty()) {
            createAlert("low_confidence", "低置信度识别提醒",
                    String.format("近期存在 %d 条低置信度识别结果，建议补拍清晰叶片图或人工复核。",
                            lowConfidence.size()),
                    "warning");
        }

        for (Map<String, Object> item : diseaseDist) {
            int value = ((Number) item.getOrDefault("value", 0)).intValue();
            if (value >= 3) {
                createAlert("disease_hotspot", "病害高频提醒",
                        String.format("“%s” 已累计出现 %d 次，请优先检查相关作物区域。", item.get("name"), value),
                        "info");
            }
        }
    }

    private void createAlert(String type, String title, String content, String level) {
        SentimentAlert alert = new SentimentAlert();
        alert.setAlertType(type);
        alert.setTitle(title);
        alert.setContent(content);
        alert.setLevel(level);
        alertMapper.insert(alert);
        pushService.pushAlert(title, level);
        log.info("Alert created: {}", title);
    }

    public Map<String, Object> getAlerts(int limit) {
        Map<String, Object> result = new HashMap<>();
        result.put("list", alertMapper.findRecent(limit));
        result.put("unreadCount", alertMapper.countUnread());
        return result;
    }

    public void markRead(Long id) {
        alertMapper.markRead(id);
    }

    public void markAllRead() {
        alertMapper.markAllRead();
    }
}
