package com.textanalysis.service;

import com.textanalysis.dto.DiseaseApiResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestTemplate;

import java.util.Map;

@Service
@RequiredArgsConstructor
public class DiseaseApiClient {
    private final RestTemplate restTemplate;

    @Value("${disease.api.base-url:http://127.0.0.1:8001}")
    private String diseaseApiBaseUrl;

    public DiseaseApiResponse recognize(String base64Image, boolean enableGradcam) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        Map<String, Object> body = Map.of(
                "image", base64Image,
                "top_k", 3,
                "enable_gradcam", enableGradcam
        );
        try {
            return restTemplate.postForObject(
                    diseaseApiBaseUrl + "/recognize",
                    new HttpEntity<>(body, headers),
                    DiseaseApiResponse.class
            );
        } catch (ResourceAccessException e) {
            throw new IllegalStateException("Python 疾病识别服务未启动，请先运行 python/disease_api.py（端口 8001）", e);
        }
    }
}
