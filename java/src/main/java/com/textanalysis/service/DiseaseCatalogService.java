package com.textanalysis.service;

import com.textanalysis.entity.DiseaseClass;
import com.textanalysis.mapper.DiseaseClassMapper;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@Slf4j
@RequiredArgsConstructor
public class DiseaseCatalogService {
    public static final String MODEL_KEY = "mobilevit_s_common_mixed_distill";
    public static final String CLASS_SET = "common_mixed_27";

    private final DiseaseClassMapper diseaseClassMapper;
    private volatile boolean seeded;

    @PostConstruct
    public void initDiseaseClasses() {
        try {
            ensureSeeded();
        } catch (Exception e) {
            log.warn("Disease class initialization skipped: {}", e.getMessage());
        }
    }

    public synchronized void ensureSeeded() {
        if (seeded) {
            return;
        }
        for (DiseaseClass diseaseClass : seedClasses()) {
            DiseaseClass existing = diseaseClassMapper.findByClassId(MODEL_KEY, diseaseClass.getClassId());
            if (existing == null) {
                diseaseClassMapper.insert(diseaseClass);
            } else {
                diseaseClassMapper.updateByClassId(diseaseClass);
            }
        }
        seeded = true;
    }

    public List<DiseaseClass> listClasses() {
        ensureSeeded();
        return diseaseClassMapper.findAll(MODEL_KEY);
    }

    public DiseaseClass getClass(Integer classId) {
        ensureSeeded();
        return diseaseClassMapper.findByClassId(MODEL_KEY, classId);
    }

    private static List<DiseaseClass> seedClasses() {
        return List.of(
                cls(0, 0, "苹果黑星病", "Apple Scab", "Apple___Apple_scab", "Apple_Scab_Leaf", "matched", 0,
                        "叶片出现橄榄绿色至黑色霉状病斑，严重时叶片卷曲、早落，果面可形成木栓化疤痕。",
                        "清除病叶病果；萌芽前喷石硫合剂；生长期交替使用三唑类或甲氧基丙烯酸酯类药剂；保持果园通风透光。"),
                cls(1, 2, "苹果锈病", "Apple Cedar Rust", "Apple___Cedar_apple_rust", "Apple_rust_leaf", "matched", 0,
                        "叶面出现橙黄色圆斑，后期叶背产生毛状锈孢子器，重病叶易早落。",
                        "清除桧柏等转主寄主；展叶期喷三唑酮、腈菌唑等药剂；多雨年份缩短喷药间隔。"),
                cls(2, 4, "蓝莓健康", "Blueberry Healthy", "Blueberry___healthy", "Blueberry_leaf", "matched", 1,
                        "植株生长正常，叶片浓绿，无明显病斑或异常症状。",
                        "无需病害防治；保持酸性土壤和良好排水，定期补充有机质。"),
                cls(3, 6, "樱桃健康", "Cherry Healthy", "Cherry___healthy", "Cherry_leaf", "matched", 1,
                        "叶片舒展、颜色正常，无明显病斑。",
                        "无需病害防治；注意排水、防涝和树势管理。"),
                cls(4, 7, "玉米灰斑病", "Corn Gray Leaf Spot", "Corn___Cercospora_leaf_spot Gray_leaf_spot", "Corn_Gray_leaf_spot", "matched", 0,
                        "叶片出现灰色至褐色矩形条斑，病斑平行叶脉排列，后期融合导致枯焦。",
                        "选用抗病品种；合理密植；发病初期喷苯醚甲环唑或吡唑醚菌酯；收获后深翻病残体。"),
                cls(5, 8, "玉米锈病", "Corn Common Rust", "Corn___Common_rust", "Corn_rust_leaf", "matched", 0,
                        "叶片两面散生黄褐色至红褐色疱状突起，破裂后散出锈色粉末。",
                        "选用抗病品种；增施磷钾肥；发病初期喷戊唑醇或三唑酮。"),
                cls(6, 9, "玉米北方叶枯病", "Corn Northern Leaf Blight", "Corn___Northern_Leaf_Blight", "Corn_leaf_blight", "matched", 0,
                        "叶片出现长梭形灰褐色大斑，多斑融合后造成叶片枯死。",
                        "选用抗病品种；重病田轮作；大喇叭口期至灌浆期喷嘧菌酯或丙环唑。"),
                cls(7, 10, "玉米健康", "Corn Healthy", "Corn___healthy", "", "pv_only_healthy_anchor", 1,
                        "植株生长正常，叶片浓绿，无病斑或生长异常。",
                        "无需病害防治；关键期注意水肥管理和田间巡查。"),
                cls(8, 11, "葡萄黑腐病", "Grape Black Rot", "Grape___Black_rot", "grape_leaf_black_rot", "matched", 0,
                        "叶片出现红褐色圆斑，果实受害后皱缩并变黑。",
                        "冬季清园；萌芽后至套袋前定期喷保护性杀菌剂；改善架面通风。"),
                cls(9, 14, "葡萄健康", "Grape Healthy", "Grape___healthy", "grape_leaf", "matched", 1,
                        "叶片舒展、颜色正常，无病斑。",
                        "无需病害防治；雨季可加强预防性喷药和通风管理。"),
                cls(10, 17, "桃子健康", "Peach Healthy", "Peach___healthy", "Peach_leaf", "matched", 1,
                        "叶片颜色正常，无病斑或明显异常。",
                        "无需病害防治；注意排水、防涝和冬季修剪。"),
                cls(11, 18, "甜椒细菌性斑点病", "Bell Pepper Bacterial Spot", "Pepper,_bell___Bacterial_spot", "Bell_pepper_leaf_spot", "matched", 0,
                        "叶片出现水渍状深绿色小斑点，扩大为褐色坏死斑并有黄晕。",
                        "使用无病种子；发病初期喷铜制剂；雨后排水，避免高湿；与非茄科作物轮作。"),
                cls(12, 19, "甜椒健康", "Bell Pepper Healthy", "Pepper,_bell___healthy", "Bell_pepper_leaf", "matched", 1,
                        "植株生长正常，叶片浓绿，无病斑。",
                        "无需病害防治；保持棚内通风和合理水肥。"),
                cls(13, 20, "马铃薯早疫病", "Potato Early Blight", "Potato___Early_blight", "Potato_leaf_early_blight", "matched", 0,
                        "叶片出现暗褐色同心轮纹病斑，老叶先发病，严重时叶片枯焦。",
                        "选用无病种薯；增施有机肥和钾肥；发病初期喷代森锰锌或嘧菌酯。"),
                cls(14, 21, "马铃薯晚疫病", "Potato Late Blight", "Potato___Late_blight", "Potato_leaf_late_blight", "matched", 0,
                        "叶片出现水渍状暗绿色斑，湿度大时叶背有白霉，发展快。",
                        "使用抗病品种和无病种薯；发病前喷保护剂；发现中心病株及时拔除并全田防控。"),
                cls(15, 22, "马铃薯健康", "Potato Healthy", "Potato___healthy", "", "pv_only_healthy_anchor", 1,
                        "叶片浓绿舒展，无明显异常。",
                        "无需病害防治；注意轮作倒茬，减少土传病害积累。"),
                cls(16, 23, "树莓健康", "Raspberry Healthy", "Raspberry___healthy", "Raspberry_leaf", "matched", 1,
                        "叶片颜色正常，无病斑。",
                        "无需病害防治；浅根作物需保持土壤湿润。"),
                cls(17, 24, "大豆健康", "Soybean Healthy", "Soybean___healthy", "Soyabean_leaf", "matched", 1,
                        "植株生长正常，根系和叶片无明显病虫害。",
                        "无需病害防治；避免过量氮肥，保持田间通风。"),
                cls(18, 25, "南瓜白粉病", "Squash Powdery Mildew", "Squash___Powdery_mildew", "Squash_Powdery_mildew_leaf", "matched", 0,
                        "叶片表面覆盖白色粉状物，严重时叶片枯黄、植株早衰。",
                        "选用抗病品种；合理密植；发病初期喷醚菌酯或硫制剂；避免偏施氮肥。"),
                cls(19, 28, "番茄细菌性斑点病", "Tomato Bacterial Spot", "Tomato___Bacterial_spot", "Tomato_leaf_bacterial_spot", "matched", 0,
                        "叶片出现水渍状暗色小斑点，后变为黑色坏死斑并有黄晕。",
                        "种子消毒；发病初期喷铜制剂；减少叶面带水作业。"),
                cls(20, 29, "番茄早疫病", "Tomato Early Blight", "Tomato___Early_blight", "Tomato_Early_blight_leaf", "matched", 0,
                        "叶片出现同心轮纹状圆形病斑，常由下部老叶开始。",
                        "与非茄科作物轮作；高畦栽培；发病前后使用代森锰锌、嘧菌酯等药剂。"),
                cls(21, 30, "番茄晚疫病", "Tomato Late Blight", "Tomato___Late_blight", "Tomato_leaf_late_blight", "matched", 0,
                        "叶片出现水渍状暗绿色不规则斑，低温高湿时快速流行。",
                        "加强通风排湿；发病前喷保护剂；发现中心病株及时清除。"),
                cls(22, 31, "番茄叶霉病", "Tomato Leaf Mold", "Tomato___Leaf_Mold", "Tomato_mold_leaf", "matched", 0,
                        "叶面淡黄斑，叶背有灰紫色至紫褐色霉层。",
                        "选用抗病品种；棚室加强放风排湿；发病初期喷嘧菌酯或啶酰菌胺。"),
                cls(23, 32, "番茄斑枯病", "Tomato Septoria Leaf Spot", "Tomato___Septoria_leaf_spot", "Tomato_Septoria_leaf_spot", "matched", 0,
                        "叶片出现小圆斑，中央灰白、边缘深褐，中心有黑色小粒点。",
                        "清除病残体；轮作；发病初期喷苯醚甲环唑或戊唑醇。"),
                cls(24, 35, "番茄黄化曲叶病毒病", "Tomato Yellow Leaf Curl Virus", "Tomato___Tomato_Yellow_Leaf_Curl_Virus", "Tomato_leaf_yellow_virus", "matched", 0,
                        "新叶变小、卷曲、黄化，植株矮化，常由烟粉虱传播。",
                        "选用抗 TYLCV 品种；苗期覆盖防虫网；统防烟粉虱；病株及时拔除。"),
                cls(25, 36, "番茄花叶病毒病", "Tomato Mosaic Virus", "Tomato___Tomato_mosaic_virus", "Tomato_leaf_mosaic_virus", "matched", 0,
                        "叶片出现深浅绿色相间花叶斑驳，皱缩畸形，果实可能有环斑。",
                        "使用无毒种子；工具和手部消毒；防治蚜虫；病株尽早清除。"),
                cls(26, 37, "番茄健康", "Tomato Healthy", "Tomato___healthy", "Tomato_leaf", "matched", 1,
                        "叶片翠绿舒展，茎秆健壮，无病斑或虫害。",
                        "无需病害防治；注意合理整枝、通风和水肥管理。")
        );
    }

    private static DiseaseClass cls(int classId, int originalClassId, String nameZh, String nameEn,
                                    String folderName, String plantdocFolder, String status, int healthy,
                                    String symptoms, String treatment) {
        DiseaseClass c = new DiseaseClass();
        c.setModelKey(MODEL_KEY);
        c.setClassSet(CLASS_SET);
        c.setClassId(classId);
        c.setOriginalClassId(originalClassId);
        c.setNameZh(nameZh);
        c.setNameEn(nameEn);
        c.setFolderName(folderName);
        c.setPlantdocFolder(plantdocFolder);
        c.setExperimentStatus(status);
        c.setIsHealthy(healthy);
        c.setSymptoms(symptoms);
        c.setTreatment(treatment);
        return c;
    }
}
