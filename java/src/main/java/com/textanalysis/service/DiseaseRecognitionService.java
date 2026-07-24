package com.textanalysis.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.textanalysis.dto.DiseaseApiResponse;
import com.textanalysis.dto.DiseasePredictionDto;
import com.textanalysis.dto.DiseaseRecognizeResponse;
import com.textanalysis.entity.DiseaseClass;
import com.textanalysis.entity.DiseaseRecord;
import com.textanalysis.mapper.DiseaseRecordMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.format.DateTimeFormatter;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

@Service
@RequiredArgsConstructor
public class DiseaseRecognitionService {
    private final DiseaseApiClient diseaseApiClient;
    private final DiseaseCatalogService diseaseCatalogService;
    private final DiseaseRecordMapper diseaseRecordMapper;
    private final ObjectMapper objectMapper;

    @Value("${disease.storage.upload-dir:uploads/disease}")
    private String uploadDir;

    public DiseaseRecognizeResponse recognize(MultipartFile file, boolean enableGradcam, Long userId) throws IOException {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("请上传叶片图片");
        }
        String contentType = file.getContentType();
        if (contentType == null || !contentType.startsWith("image/")) {
            throw new IllegalArgumentException("仅支持图片文件");
        }

        Path savedImage = saveOriginalImage(file);
        String base64 = Base64.getEncoder().encodeToString(file.getBytes());
        DiseaseApiResponse apiResponse = diseaseApiClient.recognize(base64, enableGradcam);
        if (apiResponse == null || apiResponse.getTop1() == null) {
            throw new IllegalStateException("疾病识别服务未返回有效结果");
        }

        normalizePredictions(apiResponse);
        DiseaseRecord record = buildRecord(apiResponse, savedImage, enableGradcam, userId);
        diseaseRecordMapper.insert(record);
        return toResponse(record, apiResponse);
    }

    public Map<String, Object> history(int page, int size) {
        int safePage = Math.max(page, 1);
        int safeSize = Math.min(Math.max(size, 1), 50);
        int offset = (safePage - 1) * safeSize;
        Map<String, Object> result = new HashMap<>();
        result.put("list", diseaseRecordMapper.findRecent(offset, safeSize));
        result.put("total", diseaseRecordMapper.countAll());
        result.put("page", safePage);
        result.put("size", safeSize);
        return result;
    }

    public DiseaseRecord detail(Long id) {
        DiseaseRecord record = diseaseRecordMapper.findById(id);
        if (record == null) {
            throw new IllegalArgumentException("识别记录不存在");
        }
        return record;
    }

    public byte[] exportZip(Long id) throws IOException {
        DiseaseRecord record = detail(id);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try (ZipOutputStream zip = new ZipOutputStream(out)) {
            zip.putNextEntry(new ZipEntry("result.json"));
            zip.write(objectMapper.writerWithDefaultPrettyPrinter().writeValueAsBytes(record));
            zip.closeEntry();

            Path image = Path.of(record.getOriginalImage());
            if (Files.exists(image)) {
                zip.putNextEntry(new ZipEntry("original" + getFileExtension(image.getFileName().toString())));
                Files.copy(image, zip);
                zip.closeEntry();
            }
        }
        return out.toByteArray();
    }

    private Path saveOriginalImage(MultipartFile file) throws IOException {
        String originalName = StringUtils.cleanPath(file.getOriginalFilename() == null ? "leaf.jpg" : file.getOriginalFilename());
        String extension = getFileExtension(originalName);
        Path dir = Path.of(uploadDir, "original").toAbsolutePath().normalize();
        Files.createDirectories(dir);
        Path target = dir.resolve(UUID.randomUUID() + extension).normalize();
        file.transferTo(target);
        return target;
    }

    private void normalizePredictions(DiseaseApiResponse apiResponse) {
        if (apiResponse.getTop3() != null) {
            for (DiseasePredictionDto prediction : apiResponse.getTop3()) {
                enrichPrediction(prediction);
            }
        }
        enrichPrediction(apiResponse.getTop1());
        DiseaseClass topClass = diseaseCatalogService.getClass(apiResponse.getTop1().getClassId());
        if (topClass != null) {
            apiResponse.setSymptoms(topClass.getSymptoms());
            apiResponse.setTreatment(topClass.getTreatment());
            apiResponse.setHealthy(topClass.getIsHealthy() == 1);
        }
    }

    private void enrichPrediction(DiseasePredictionDto prediction) {
        if (prediction == null || prediction.getClassId() == null) {
            return;
        }
        DiseaseClass diseaseClass = diseaseCatalogService.getClass(prediction.getClassId());
        if (diseaseClass == null) {
            return;
        }
        prediction.setNameZh(diseaseClass.getNameZh());
        prediction.setNameEn(diseaseClass.getNameEn());
        prediction.setConfidence(scale(prediction.getConfidence()));
    }

    private DiseaseRecord buildRecord(DiseaseApiResponse apiResponse, Path savedImage, boolean enableGradcam, Long userId) throws IOException {
        List<DiseasePredictionDto> top3 = apiResponse.getTop3() == null ? List.of(apiResponse.getTop1()) : apiResponse.getTop3();
        DiseasePredictionDto top1 = apiResponse.getTop1();
        DiseasePredictionDto top2 = top3.size() > 1 ? top3.get(1) : null;
        DiseasePredictionDto top3Item = top3.size() > 2 ? top3.get(2) : null;

        DiseaseRecord record = new DiseaseRecord();
        record.setUserId(userId);
        record.setModelKey(DiseaseCatalogService.MODEL_KEY);
        record.setClassSet(DiseaseCatalogService.CLASS_SET);
        record.setOriginalImage(savedImage.toString());
        record.setPredictedClass(top1.getClassId());
        record.setPredictedNameZh(top1.getNameZh());
        record.setConfidence(scale(top1.getConfidence()));
        if (top2 != null) {
            record.setTop2Class(top2.getClassId());
            record.setTop2NameZh(top2.getNameZh());
            record.setTop2Confidence(scale(top2.getConfidence()));
        }
        if (top3Item != null) {
            record.setTop3Class(top3Item.getClassId());
            record.setTop3NameZh(top3Item.getNameZh());
            record.setTop3Confidence(scale(top3Item.getConfidence()));
        }
        record.setTop3Json(objectMapper.writeValueAsString(top3));
        record.setSymptoms(apiResponse.getSymptoms());
        record.setTreatment(apiResponse.getTreatment());
        record.setIsHealthy(Boolean.TRUE.equals(apiResponse.getHealthy()) ? 1 : 0);
        record.setGradcamEnabled(enableGradcam ? 1 : 0);
        record.setGradcamImage(null);
        return record;
    }

    private DiseaseRecognizeResponse toResponse(DiseaseRecord record, DiseaseApiResponse apiResponse) {
        DiseaseRecognizeResponse response = new DiseaseRecognizeResponse();
        response.setRecordId(record.getId());
        response.setRequestId(apiResponse.getRequestId());
        response.setModelKey(record.getModelKey());
        response.setClassSet(record.getClassSet());
        response.setTop1(apiResponse.getTop1());
        response.setTop3(apiResponse.getTop3());
        response.setSymptoms(record.getSymptoms());
        response.setTreatment(record.getTreatment());
        response.setHealthy(record.getIsHealthy() == 1);
        response.setGradcamEnabled(record.getGradcamEnabled() == 1);
        response.setGradcamImage(apiResponse.getGradcamImage());
        response.setGradcamMessage(apiResponse.getGradcamMessage());
        response.setOriginalImage(record.getOriginalImage());
        response.setCreatedAt(record.getCreatedAt() == null ? null : record.getCreatedAt().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));
        return response;
    }

    private BigDecimal scale(BigDecimal value) {
        if (value == null) {
            return BigDecimal.ZERO;
        }
        return value.setScale(6, RoundingMode.HALF_UP);
    }

    private String getFileExtension(String filename) {
        int dot = filename.lastIndexOf('.');
        if (dot < 0 || dot == filename.length() - 1) {
            return ".jpg";
        }
        return filename.substring(dot);
    }
}
