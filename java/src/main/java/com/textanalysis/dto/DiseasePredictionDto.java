package com.textanalysis.dto;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class DiseasePredictionDto {
    private Integer classId;
    private String nameZh;
    private String nameEn;
    private BigDecimal confidence;
}
