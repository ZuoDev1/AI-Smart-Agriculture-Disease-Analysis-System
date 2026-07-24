package com.textanalysis.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

import java.util.List;

@Data
public class DiseaseApiResponse {
    private String requestId;
    private String modelKey;
    private String classSet;
    private DiseasePredictionDto top1;
    private List<DiseasePredictionDto> top3;
    private String symptoms;
    private String treatment;
    @JsonProperty("isHealthy")
    private Boolean healthy;
    private String gradcamImage;
    private String gradcamMessage;
}
