package com.textanalysis.controller;

import com.textanalysis.common.Result;
import com.textanalysis.dto.DiseaseRecognizeResponse;
import com.textanalysis.entity.DiseaseClass;
import com.textanalysis.entity.DiseaseRecord;
import com.textanalysis.service.DiseaseCatalogService;
import com.textanalysis.service.DiseaseRecognitionService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/disease")
@RequiredArgsConstructor
public class DiseaseRecognitionController {
    private final DiseaseRecognitionService diseaseRecognitionService;
    private final DiseaseCatalogService diseaseCatalogService;

    @PostMapping("/recognize")
    public Result<DiseaseRecognizeResponse> recognize(
            @RequestParam("file") MultipartFile file,
            @RequestParam(defaultValue = "false") boolean gradcam,
            @RequestAttribute(value = "userId", required = false) Long userId) throws IOException {
        return Result.ok(diseaseRecognitionService.recognize(file, gradcam, userId));
    }

    @GetMapping("/classes")
    public Result<List<DiseaseClass>> classes() {
        return Result.ok(diseaseCatalogService.listClasses());
    }

    @GetMapping("/history")
    public Result<Map<String, Object>> history(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size) {
        return Result.ok(diseaseRecognitionService.history(page, size));
    }

    @GetMapping("/detail/{id}")
    public Result<DiseaseRecord> detail(@PathVariable Long id) {
        return Result.ok(diseaseRecognitionService.detail(id));
    }

    @GetMapping("/export/{id}")
    public ResponseEntity<byte[]> export(@PathVariable Long id) throws IOException {
        byte[] zip = diseaseRecognitionService.exportZip(id);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=disease_record_" + id + ".zip")
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .body(zip);
    }
}
