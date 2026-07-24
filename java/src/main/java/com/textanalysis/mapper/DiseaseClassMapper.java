package com.textanalysis.mapper;

import com.textanalysis.entity.DiseaseClass;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface DiseaseClassMapper {
    int insert(DiseaseClass diseaseClass);

    int updateByClassId(DiseaseClass diseaseClass);

    int countByModelKey(@Param("modelKey") String modelKey);

    List<DiseaseClass> findAll(@Param("modelKey") String modelKey);

    DiseaseClass findByClassId(@Param("modelKey") String modelKey, @Param("classId") Integer classId);
}
