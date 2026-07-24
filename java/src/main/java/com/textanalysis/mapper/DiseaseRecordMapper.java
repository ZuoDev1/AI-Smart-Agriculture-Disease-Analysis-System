package com.textanalysis.mapper;

import com.textanalysis.entity.DiseaseRecord;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

@Mapper
public interface DiseaseRecordMapper {
    int insert(DiseaseRecord record);

    DiseaseRecord findById(@Param("id") Long id);

    List<DiseaseRecord> findRecent(@Param("offset") int offset, @Param("limit") int limit);

    int countAll();

    int countHealthy();

    Double averageConfidence();

    List<Map<String, Object>> countByDisease(@Param("limit") int limit);

    List<DiseaseRecord> findLowConfidence(@Param("threshold") double threshold, @Param("limit") int limit);

    List<Map<String, Object>> countByDate(@Param("days") int days);

    List<Map<String, Object>> countByHour();
}
