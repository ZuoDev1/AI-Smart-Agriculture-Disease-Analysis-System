package com.textanalysis.entity;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class DiseaseClass {
    private Long id;
    private String modelKey;
    private String classSet;
    private Integer classId;
    private Integer originalClassId;
    private String nameZh;
    private String nameEn;
    private String folderName;
    private String plantdocFolder;
    private String experimentStatus;
    private String symptoms;
    private String treatment;
    private Integer isHealthy;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
