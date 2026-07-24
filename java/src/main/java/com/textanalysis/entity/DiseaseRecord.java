package com.textanalysis.entity;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class DiseaseRecord {
    private Long id;
    private Long userId;
    private String modelKey;
    private String classSet;
    private String originalImage;
    private Integer predictedClass;
    private String predictedNameZh;
    private BigDecimal confidence;
    private Integer top2Class;
    private String top2NameZh;
    private BigDecimal top2Confidence;
    private Integer top3Class;
    private String top3NameZh;
    private BigDecimal top3Confidence;
    private String top3Json;
    private String symptoms;
    private String treatment;
    private Integer isHealthy;
    private Integer gradcamEnabled;
    private String gradcamImage;
    private String exportZip;
    private LocalDateTime createdAt;
}
