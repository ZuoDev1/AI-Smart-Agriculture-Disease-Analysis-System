package com.textanalysis.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.textanalysis.dto.ChatRequest;
import com.textanalysis.entity.DiseaseRecord;
import com.textanalysis.entity.LlmReport;
import com.textanalysis.mapper.LlmReportMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class LlmService {

    private final RestTemplate restTemplate;
    private final LlmReportMapper reportMapper;
    private final DiseaseAnalyticsService diseaseAnalyticsService;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Value("${llm.enabled:false}")
    private boolean llmEnabled;

    @Value("${llm.api-url:}")
    private String apiUrl;

    @Value("${llm.api-key:}")
    private String apiKey;

    @Value("${llm.model:deepseek-chat}")
    private String model;

    public Map<String, Object> generateReport(String username) {
        Map<String, Object> stats = diseaseAnalyticsService.getStats();
        String prompt = buildPrompt(stats);
        String content;
        String source;

        if (isLlmReady()) {
            try {
                content = callLlmApi(prompt);
                source = "llm";
            } catch (Exception e) {
                log.warn("LLM call failed, using rule-based fallback: {}", e.getMessage());
                content = generateRuleBasedReport(stats);
                source = "rule_fallback";
            }
        } else {
            content = generateRuleBasedReport(stats);
            source = "rule_engine";
        }

        LlmReport report = new LlmReport();
        report.setReportType("agriculture_monitor");
        report.setContent(content);
        report.setCreatedBy(username);
        reportMapper.insert(report);

        Map<String, Object> result = new HashMap<>();
        result.put("content", content);
        result.put("source", source);
        result.put("llmEnabled", llmEnabled);
        result.put("reportId", report.getId());
        return result;
    }

    public List<LlmReport> getHistory(int limit) {
        return reportMapper.findRecent(limit);
    }

    public Map<String, Object> getConfig() {
        Map<String, Object> cfg = new HashMap<>();
        cfg.put("enabled", isLlmReady());
        cfg.put("model", model);
        return cfg;
    }

    public Map<String, Object> chat(List<ChatRequest.ChatMessage> messages) {
        if (!isLlmReady()) {
            throw new IllegalStateException("请先在 application.yml 中设置 llm.enabled=true 并配置 llm.api-key");
        }
        if (messages == null || messages.isEmpty()) {
            throw new IllegalArgumentException("消息不能为空");
        }

        List<Map<String, String>> payload = new ArrayList<>();
        payload.add(Map.of("role", "system", "content",
                "你是智慧农业病害识别与防治助手，擅长植物病害识别结果解读、田间管理建议、农业数据分析和防治方案组织。"
                        + "回答要围绕叶片病害、模型置信度、Grad-CAM 热力图、症状说明和防治建议展开。"
                        + "如果用户询问系统功能，请说明图片识别、病灶热力图、预警、报告和农业文本研判这些模块。"));

        for (ChatRequest.ChatMessage msg : messages) {
            if (msg.getRole() == null || msg.getContent() == null || msg.getContent().isBlank()) {
                continue;
            }
            String role = msg.getRole();
            if (!"user".equals(role) && !"assistant".equals(role)) {
                continue;
            }
            payload.add(Map.of("role", role, "content", msg.getContent().trim()));
        }
        if (payload.size() <= 1) {
            throw new IllegalArgumentException("请至少发送一条有效消息");
        }

        try {
            String reply = callLlmApiWithMessages(payload);
            Map<String, Object> result = new HashMap<>();
            result.put("content", reply);
            result.put("model", model);
            return result;
        } catch (Exception e) {
            log.error("LLM chat failed", e);
            throw new IllegalStateException("大模型调用失败：" + e.getMessage());
        }
    }

    private boolean isLlmReady() {
        return llmEnabled && apiKey != null && !apiKey.isBlank();
    }

    private String buildPrompt(Map<String, Object> stats) {
        return "你是一名智慧农业病虫害监测专家。请根据以下识别统计数据生成一份简洁的中文农业病害分析报告（300-400字）。"
                + "报告必须包含：总体识别概况、主要病害分布、模型置信度与数据质量、田间防治建议。"
                + "请使用 Markdown 小标题和要点列表，内容只围绕植物病害识别与农业防治。"
                + "\n\n数据：" + stats;
    }

    private String callLlmApi(String prompt) throws Exception {
        return callLlmApiWithMessages(List.of(Map.of("role", "user", "content", prompt)));
    }

    private String callLlmApiWithMessages(List<Map<String, String>> messages) throws Exception {
        Map<String, Object> body = new HashMap<>();
        body.put("model", model);
        body.put("messages", messages);
        body.put("temperature", 0.4);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setBearerAuth(apiKey);

        ResponseEntity<String> response = restTemplate.postForEntity(
                apiUrl, new HttpEntity<>(body, headers), String.class);

        JsonNode root = objectMapper.readTree(response.getBody());
        String content = root.path("choices").path(0).path("message").path("content").asText();
        if (content == null || content.isBlank()) {
            throw new IllegalStateException("大模型返回内容为空");
        }
        return content;
    }

    private String generateRuleBasedReport(Map<String, Object> stats) {
        int total = number(stats.get("totalRecords")).intValue();
        int healthy = number(stats.get("healthyCount")).intValue();
        int diseased = number(stats.get("diseasedCount")).intValue();
        double avgConfidence = number(stats.get("avgConfidence")).doubleValue();
        double lowThreshold = number(stats.get("lowConfidenceThreshold")).doubleValue();
        List<Map<String, Object>> diseases = asMapList(stats.get("diseaseDistribution"));
        List<DiseaseRecord> lowConfidence = asRecordList(stats.get("lowConfidenceRecords"));
        List<DiseaseRecord> recent = asRecordList(stats.get("recentRecords"));

        StringBuilder sb = new StringBuilder();
        sb.append("# 农业病害识别与防治分析报告\n\n");
        sb.append("## 一、总体识别概况\n");
        if (total == 0) {
            sb.append("当前暂无病害识别记录。建议先在“病害识别”页面上传真实叶片图片，形成基础样本后再生成报告。\n\n");
        } else {
            sb.append(String.format("系统当前累计识别 %d 次，其中疑似病害 %d 次，健康样本 %d 次，平均置信度 %.1f%%。\n\n",
                    total, diseased, healthy, avgConfidence * 100));
        }

        sb.append("## 二、主要病害分布\n");
        if (diseases.isEmpty()) {
            sb.append("暂无明显病害分布数据，当前样本以健康或未积累记录为主。\n");
        } else {
            for (int i = 0; i < Math.min(5, diseases.size()); i++) {
                Map<String, Object> item = diseases.get(i);
                sb.append(String.format("- %s：%s 次，平均置信度 %.1f%%\n",
                        item.get("name"),
                        item.get("value"),
                        number(item.get("avgConfidence")).doubleValue() * 100));
            }
        }

        sb.append("\n## 三、模型置信度与数据质量\n");
        if (lowConfidence.isEmpty()) {
            sb.append(String.format("暂无低于 %.0f%% 的低置信度识别记录，当前模型输出较稳定。\n", lowThreshold * 100));
        } else {
            sb.append(String.format("存在 %d 条低置信度记录，建议人工复核图片清晰度、叶片占比和拍摄光照。\n", lowConfidence.size()));
        }

        sb.append("\n## 四、田间防治建议\n");
        if (!recent.isEmpty()) {
            DiseaseRecord latest = recent.get(0);
            sb.append(String.format("最近一次识别为“%s”，置信度 %.1f%%。建议结合叶片实物症状、田间湿度和发病范围综合判断。\n",
                    latest.getPredictedNameZh(), latest.getConfidence().doubleValue() * 100));
        }
        sb.append("对高频病害类别应优先开展田间巡查；对低置信度结果不建议直接用药，应补拍样本或人工确认后再制定防治方案。");
        return sb.toString();
    }

    private Number number(Object value) {
        return value instanceof Number n ? n : 0;
    }

    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> asMapList(Object value) {
        if (value instanceof List<?> list) {
            return (List<Map<String, Object>>) list;
        }
        return List.of();
    }

    @SuppressWarnings("unchecked")
    private List<DiseaseRecord> asRecordList(Object value) {
        if (value instanceof List<?> list) {
            return (List<DiseaseRecord>) list;
        }
        return List.of();
    }
}
