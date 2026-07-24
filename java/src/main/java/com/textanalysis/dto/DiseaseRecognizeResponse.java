package com.textanalysis.dto;

import lombok.Data;

import java.util.List;

@Data
public class DiseaseRecognizeResponse {
    private Long recordId;
    private String requestId;
    private String modelKey;
    private String classSet;
    private DiseasePredictionDto top1;
    private List<DiseasePredictionDto> top3;
    private String symptoms;
    private String treatment;
    private Boolean healthy;
    private Boolean gradcamEnabled;
    private String gradcamImage;
    private String gradcamMessage;
    private String originalImage;
    private String createdAt;
}
