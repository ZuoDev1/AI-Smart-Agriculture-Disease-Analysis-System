-- 病虫害防治智能监测与决策支持系统 - 数据库初始化脚本
-- 目标：重建新业务库 pest_monitor_db，兼容项目 B 原有文本分析能力，并新增病害识别/农业舆情/综合报告相关表。
-- MySQL: 8.0+

CREATE DATABASE IF NOT EXISTS pest_monitor_db
  DEFAULT CHARACTER SET utf8mb4
  DEFAULT COLLATE utf8mb4_unicode_ci;

USE pest_monitor_db;

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

DROP TABLE IF EXISTS disease_alert;
DROP TABLE IF EXISTS disease_record;
DROP TABLE IF EXISTS disease_class;
DROP TABLE IF EXISTS agri_news_article;
DROP TABLE IF EXISTS agri_news_source;
DROP TABLE IF EXISTS llm_report;
DROP TABLE IF EXISTS sentiment_alert;
DROP TABLE IF EXISTS daily_stats;
DROP TABLE IF EXISTS hot_topic;
DROP TABLE IF EXISTS analysis_result;
DROP TABLE IF EXISTS raw_text;
DROP TABLE IF EXISTS collection_task;
DROP TABLE IF EXISTS data_source;
DROP TABLE IF EXISTS sys_user;

SET FOREIGN_KEY_CHECKS = 1;

-- 用户表：保留项目 B 登录/JWT 能力。
CREATE TABLE sys_user (
    id          BIGINT PRIMARY KEY AUTO_INCREMENT,
    username    VARCHAR(50)  NOT NULL UNIQUE COMMENT '用户名',
    password    VARCHAR(255) NOT NULL COMMENT 'BCrypt 密码',
    nickname    VARCHAR(50)  COMMENT '昵称',
    role        VARCHAR(20)  DEFAULT 'user' COMMENT 'admin/user',
    created_at  DATETIME     DEFAULT CURRENT_TIMESTAMP,
    updated_at  DATETIME     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='系统用户表';

-- 数据源表：兼容旧采集模块，同时将种子数据换成农业/植保相关来源。
CREATE TABLE data_source (
    id          BIGINT PRIMARY KEY AUTO_INCREMENT,
    name        VARCHAR(100) NOT NULL COMMENT '数据源名称',
    url         VARCHAR(500) NOT NULL COMMENT '采集地址',
    source_type VARCHAR(30)  NOT NULL COMMENT 'rss/web/news/comment/local',
    category    VARCHAR(30)  COMMENT '默认分类',
    status      TINYINT      DEFAULT 1 COMMENT '1启用 0禁用',
    description VARCHAR(500),
    created_at  DATETIME     DEFAULT CURRENT_TIMESTAMP,
    updated_at  DATETIME     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_status (status),
    INDEX idx_source_type (source_type)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='农业舆情数据源配置表';

-- 采集任务表：兼容旧采集任务能力。
CREATE TABLE collection_task (
    id            BIGINT PRIMARY KEY AUTO_INCREMENT,
    source_id     BIGINT,
    status        VARCHAR(20) DEFAULT 'pending' COMMENT 'pending/running/success/failed',
    total_count   INT         DEFAULT 0,
    success_count INT         DEFAULT 0,
    error_msg     TEXT,
    started_at    DATETIME,
    finished_at   DATETIME,
    created_at    DATETIME    DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_source (source_id),
    INDEX idx_status (status),
    INDEX idx_created (created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='农业数据采集任务表';

-- 原始文本表：兼容旧文本分析，同时承载农业新闻/文章原文。
CREATE TABLE raw_text (
    id           BIGINT PRIMARY KEY AUTO_INCREMENT,
    source_id    BIGINT,
    task_id      BIGINT,
    title        VARCHAR(500),
    content      MEDIUMTEXT   NOT NULL,
    author       VARCHAR(100),
    url          VARCHAR(800),
    publish_time DATETIME,
    collected_at DATETIME     DEFAULT CURRENT_TIMESTAMP,
    is_analyzed  TINYINT      DEFAULT 0 COMMENT '0未分析 1已分析',
    domain        VARCHAR(30)  DEFAULT 'agriculture' COMMENT 'agriculture/general',
    INDEX idx_source (source_id),
    INDEX idx_task (task_id),
    INDEX idx_analyzed (is_analyzed),
    INDEX idx_collected (collected_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='采集原文表';

-- 文本分析结果表：兼容旧 Python 文本分类/情感分析服务。
CREATE TABLE analysis_result (
    id                   BIGINT PRIMARY KEY AUTO_INCREMENT,
    text_id              BIGINT       NOT NULL,
    category             VARCHAR(50)  NOT NULL COMMENT '文本分类标签',
    category_confidence  DECIMAL(8,6),
    sentiment            VARCHAR(20)  NOT NULL COMMENT 'positive/negative/neutral',
    sentiment_confidence DECIMAL(8,6),
    keywords             VARCHAR(1000) COMMENT '关键词，逗号分隔',
    disease_tags         VARCHAR(1000) COMMENT '匹配到的病害标签，逗号分隔',
    analyzed_at          DATETIME     DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_text_id (text_id),
    INDEX idx_category (category),
    INDEX idx_sentiment (sentiment),
    INDEX idx_analyzed (analyzed_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='文本分类与情感分析结果表';

-- 热点话题统计表。
CREATE TABLE hot_topic (
    id         BIGINT PRIMARY KEY AUTO_INCREMENT,
    keyword    VARCHAR(100) NOT NULL,
    count      INT          DEFAULT 1,
    stat_date  DATE         NOT NULL,
    domain     VARCHAR(30)  DEFAULT 'agriculture',
    UNIQUE KEY uk_keyword_date_domain (keyword, stat_date, domain),
    INDEX idx_stat_date (stat_date),
    INDEX idx_count (count)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='热点关键词统计表';

-- 每日统计快照表。
CREATE TABLE daily_stats (
    id                       BIGINT PRIMARY KEY AUTO_INCREMENT,
    stat_date                DATE NOT NULL UNIQUE,
    total_texts              INT  DEFAULT 0,
    positive_count           INT  DEFAULT 0,
    negative_count           INT  DEFAULT 0,
    neutral_count            INT  DEFAULT 0,
    category_json            TEXT COMMENT '文本分类统计 JSON',
    disease_recognition_count INT DEFAULT 0 COMMENT '当日病害识别次数',
    disease_distribution_json TEXT COMMENT '当日病害类别分布 JSON',
    active_alert_count        INT DEFAULT 0 COMMENT '活跃预警数',
    created_at               DATETIME DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='每日统计快照表';

-- 通用舆情预警表：兼容旧舆情预警功能。
CREATE TABLE sentiment_alert (
    id          BIGINT PRIMARY KEY AUTO_INCREMENT,
    alert_type  VARCHAR(30)  NOT NULL COMMENT 'negative_spike/keyword/negative_ratio',
    title       VARCHAR(200) NOT NULL,
    content     TEXT,
    level       VARCHAR(20)  DEFAULT 'warning' COMMENT 'info/warning/danger',
    status      TINYINT      DEFAULT 0 COMMENT '0未读 1已读',
    created_at  DATETIME     DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_status (status),
    INDEX idx_created (created_at),
    INDEX idx_level (level)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='舆情预警记录表';

-- LLM 报告表：兼容旧智能报告，并新增 agriculture_monitor 报告类型。
CREATE TABLE llm_report (
    id           BIGINT PRIMARY KEY AUTO_INCREMENT,
    report_type  VARCHAR(50)  DEFAULT 'daily' COMMENT 'daily/agriculture_monitor/chat/custom',
    title        VARCHAR(200) COMMENT '报告标题',
    content      MEDIUMTEXT   NOT NULL COMMENT 'Markdown 报告正文',
    summary      TEXT COMMENT '摘要',
    created_by   VARCHAR(50),
    created_at   DATETIME     DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_report_type (report_type),
    INDEX idx_created (created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='AI 综合报告表';

-- 病害类别信息表：固定使用 27 类 common mixed pretrained augmentation 蒸馏学生模型的类别体系。
CREATE TABLE disease_class (
    id                BIGINT PRIMARY KEY AUTO_INCREMENT,
    model_key         VARCHAR(100) NOT NULL DEFAULT 'mobilevit_s_common_mixed_distill' COMMENT '模型标识',
    class_set         VARCHAR(80)  NOT NULL DEFAULT 'common_mixed_27' COMMENT '类别体系',
    class_id          TINYINT      NOT NULL COMMENT '类别编号 0-26',
    original_class_id TINYINT      COMMENT 'PlantVillage 原始 38 类编号',
    name_zh           VARCHAR(80)  NOT NULL COMMENT '中文类别名',
    name_en           VARCHAR(120) NOT NULL COMMENT '英文类别名',
    folder_name       VARCHAR(160) NOT NULL COMMENT 'PlantVillage 文件夹名',
    plantdoc_folder   VARCHAR(160) COMMENT 'PlantDoc 文件夹名',
    experiment_status VARCHAR(40)  COMMENT 'matched/pv_only_healthy_anchor',
    symptoms          TEXT COMMENT '症状描述',
    treatment         TEXT COMMENT '防治建议',
    is_healthy        TINYINT      DEFAULT 0 COMMENT '1健康类 0病害类',
    created_at        DATETIME     DEFAULT CURRENT_TIMESTAMP,
    updated_at        DATETIME     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_model_class (model_key, class_id),
    INDEX idx_class_set (class_set),
    INDEX idx_name_zh (name_zh),
    INDEX idx_healthy (is_healthy)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='病害类别信息表';

-- 病害识别记录表。
CREATE TABLE disease_record (
    id                  BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id             BIGINT COMMENT '上传用户 ID，匿名或未登录则为 NULL',
    model_key           VARCHAR(100) NOT NULL DEFAULT 'mobilevit_s_common_mixed_distill',
    class_set           VARCHAR(80)  NOT NULL DEFAULT 'common_mixed_27',
    original_image      VARCHAR(800) NOT NULL COMMENT '上传原图路径',
    predicted_class     TINYINT      NOT NULL COMMENT 'Top-1 类别 ID',
    predicted_name_zh   VARCHAR(80)  NOT NULL COMMENT 'Top-1 中文类别名',
    confidence          DECIMAL(8,6) NOT NULL COMMENT 'Top-1 置信度 0-1',
    top2_class          TINYINT,
    top2_name_zh        VARCHAR(80),
    top2_confidence     DECIMAL(8,6),
    top3_class          TINYINT,
    top3_name_zh        VARCHAR(80),
    top3_confidence     DECIMAL(8,6),
    top3_json           TEXT COMMENT '完整 Top-K JSON',
    symptoms            TEXT COMMENT '本次返回的症状说明快照',
    treatment           TEXT COMMENT '本次返回的防治建议快照',
    is_healthy          TINYINT      DEFAULT 0,
    gradcam_enabled     TINYINT      DEFAULT 0,
    gradcam_image       VARCHAR(800) COMMENT 'Grad-CAM 热力图路径',
    export_zip          VARCHAR(800) COMMENT '导出 ZIP 路径',
    created_at          DATETIME     DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_user (user_id),
    INDEX idx_model_class (model_key, predicted_class),
    INDEX idx_confidence (confidence),
    INDEX idx_healthy (is_healthy),
    INDEX idx_created (created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='病害识别记录表';

-- 农业新闻源表：如果后续完全替换 data_source，可优先使用该表；第一阶段也可以只使用 data_source。
CREATE TABLE agri_news_source (
    id                BIGINT PRIMARY KEY AUTO_INCREMENT,
    name              VARCHAR(100) NOT NULL COMMENT '来源名称',
    url               VARCHAR(800) NOT NULL COMMENT 'RSS URL 或网页地址',
    source_type       VARCHAR(20)  NOT NULL COMMENT 'rss/web',
    keywords          VARCHAR(1000) COMMENT '过滤关键词，逗号分隔',
    is_active         TINYINT      DEFAULT 1,
    last_collected_at DATETIME,
    created_at        DATETIME     DEFAULT CURRENT_TIMESTAMP,
    updated_at        DATETIME     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_active (is_active),
    INDEX idx_type (source_type)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='农业新闻采集源表';

-- 农业新闻文章表：也可由 raw_text + analysis_result 承载；该表用于更清晰的农业舆情页面。
CREATE TABLE agri_news_article (
    id             BIGINT PRIMARY KEY AUTO_INCREMENT,
    source_id      BIGINT,
    raw_text_id    BIGINT COMMENT '关联 raw_text.id，可为空',
    title          VARCHAR(500) NOT NULL,
    content        MEDIUMTEXT,
    url            VARCHAR(800),
    category       VARCHAR(50),
    sentiment      VARCHAR(20),
    keywords       VARCHAR(1000),
    disease_tags   VARCHAR(1000),
    publish_time   DATETIME,
    collected_at   DATETIME DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_source (source_id),
    INDEX idx_raw_text (raw_text_id),
    INDEX idx_sentiment (sentiment),
    INDEX idx_category (category),
    INDEX idx_collected (collected_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='农业新闻文章表';

-- 病害预警表：与 disease_class/disease_record/agri_news_article 关联。
CREATE TABLE disease_alert (
    id                BIGINT PRIMARY KEY AUTO_INCREMENT,
    title             VARCHAR(200) NOT NULL,
    content           TEXT,
    alert_type        VARCHAR(40) DEFAULT 'disease_outbreak' COMMENT 'disease_outbreak/high_freq/news_keyword/model_low_confidence',
    disease_class     TINYINT COMMENT '27 类模型类别 ID',
    disease_name_zh   VARCHAR(80),
    related_record_id BIGINT COMMENT '关联 disease_record.id',
    related_news_id   BIGINT COMMENT '关联 agri_news_article.id',
    level             VARCHAR(20) DEFAULT 'warning' COMMENT 'info/warning/danger',
    status            TINYINT     DEFAULT 0 COMMENT '0未读 1已读',
    created_at        DATETIME    DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_level (level),
    INDEX idx_disease (disease_class),
    INDEX idx_status (status),
    INDEX idx_created (created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='病害预警表';

-- 初始管理员，密码：admin123
INSERT INTO sys_user (username, password, nickname, role) VALUES
('admin', '$2b$10$PH6B00sby891aNNi/c4n5uEc3MkPHtsMauz8M68Xj6VvtUkVAZ2YO', '系统管理员', 'admin');

-- 农业/植保数据源种子数据。后续可在前端管理。
INSERT INTO data_source (name, url, source_type, category, description) VALUES
('农业农村部', 'https://www.moa.gov.cn/', 'web', '农业', '官方农业政策、病虫害防治与粮食生产信息'),
('全国农技中心', 'https://www.natesc.org.cn/', 'web', '植保', '病虫测报、植保技术与防治信息'),
('中国农业科学院', 'https://www.caas.cn/', 'web', '科研', '农业科研、病害防控与育种信息'),
('农资导报', 'https://www.nzdb.com.cn/', 'web', '农资', '农药、农资、作物防治行业资讯'),
('农民日报', 'https://www.farmer.com.cn/', 'web', '三农', '农业农村综合新闻与生产信息'),
('本地农业文本样本', 'data/samples/news_samples.csv', 'local', '农业', '本地农业新闻样本数据');

INSERT INTO agri_news_source (name, url, source_type, keywords) VALUES
('农业农村部', 'https://www.moa.gov.cn/', 'web', '病虫,病害,虫害,防治,农药,作物,粮食,蔬菜,果树'),
('全国农技中心', 'https://www.natesc.org.cn/', 'web', '病虫,测报,防治,植保,农药'),
('中国农业科学院', 'https://www.caas.cn/', 'web', '病害,虫害,育种,植保,防控'),
('农资导报', 'https://www.nzdb.com.cn/', 'web', '病虫,农药,防治,作物'),
('农民日报', 'https://www.farmer.com.cn/', 'web', '病虫,灾害,收成,种植');

-- disease_class 的 27 类种子数据建议由后端启动时从以下文件导入，避免 SQL 与 JSON 元数据重复维护：
-- code/data/common_class_indices.json
-- code/data/common_treatment_guide.json
