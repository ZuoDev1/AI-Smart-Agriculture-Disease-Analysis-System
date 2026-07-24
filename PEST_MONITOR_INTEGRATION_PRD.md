# 病虫害防治智能监测与决策支持系统融合 PRD

## Problem Statement

当前有两个独立项目：

- 项目 A：植物病害图像识别系统，核心能力是 Python 侧 MobileViT-S + 知识蒸馏模型，支持图片病害识别、Top-3、症状/防治建议和 Grad-CAM。本次融合明确使用最新训练完成的 27 类 common mixed pretrained augmentation 蒸馏学生模型。
- 项目 B：AI 智能舆情分析系统，核心能力是 Vue + Spring Boot + MyBatis + Python 文本分析服务 + MySQL，支持文本分类、情感分析、采集、预警、智能报告和仪表盘。

现在需要把两者融合为一个统一的「病虫害防治智能监测与决策支持系统」。融合后的主项目以项目 B 舆情分析系统为基础，直接修改项目 B 的前端、后端、数据库和业务命名，使其从通用舆情分析系统升级为农业病虫害监测与决策支持平台。

本次需求的关键修正是：**项目 B 可以直接修改，不需要只新增不改原文件；数据库也不沿用旧表，而是面向新业务重新建一套新表。** 项目 A 仅作为已训练模型、配置和元数据来源，不再修改项目 A 的 `code/` 目录；项目 B 只通过 HTTP API 调用病害识别能力，避免 Java 直接加载 PyTorch 模型。

## Solution

以项目 B 为融合主工程，进行业务升级：

1. 将项目 B 的系统定位从「AI 智能舆情分析系统」调整为「病虫害防治智能监测与决策支持系统」。
2. 前端直接修改现有 Vue 页面、路由、侧边栏、标题和仪表盘，同时新增病害识别、识别历史、农业舆情、综合报告等页面。
3. 后端直接修改现有 Spring Boot 工程，在原有 `com.textanalysis` 包结构下新增/改造 Controller、Service、Mapper、Entity、DTO。
4. 数据库不再受旧 `text_analysis` 表结构约束，重建新的业务库和新表，保留用户、文本分析、采集、预警、LLM 报告、病害识别等统一业务对象。
5. Python 文本分析服务继续作为项目 B 的文本 ML 服务。
6. Python 病害识别服务作为独立 FastAPI 服务运行，Spring Boot 通过 HTTP 调用；该服务适配层放在项目 B 或独立适配目录中，不写入项目 A 的 `code/`。
7. DeepSeek/兼容 OpenAI 的 LLM 能力继续由 Spring Boot 的 LLM 服务封装，用于生成农业病虫害综合报告。
8. 第一阶段优先保证本机可运行和功能闭环，不强制 Docker 化。

融合后形成三条核心业务流：

```text
病害图像识别：
用户上传叶片图片 -> Vue -> Spring Boot -> Python 病害识别 API -> 返回诊断结果 -> 入库 -> 前端展示/导出

农业舆情监测：
采集农业新闻/文章 -> Python 文本分析 -> Spring Boot 入库 -> 病害关键词匹配 -> 预警推送

综合决策报告：
汇总识别记录 + 农业新闻 + 预警数据 -> 构建 prompt -> DeepSeek 生成 Markdown 综合报告
```

## User Stories

1. As a platform user, I want the system title to reflect plant pest and disease monitoring, so that the old public-opinion system feels like a unified agriculture application.
2. As a platform user, I want to upload a leaf image for disease recognition, so that I can quickly obtain a plant disease diagnosis.
3. As a platform user, I want to see the Top-1 disease result in Chinese, so that I can understand the diagnosis immediately.
4. As a platform user, I want to see Top-3 candidate diseases with confidence scores, so that I can judge uncertainty.
5. As a platform user, I want to see symptoms and treatment suggestions, so that the diagnosis is actionable.
6. As a platform user, I want to optionally generate Grad-CAM heatmaps, so that I can see whether the model focuses on disease regions.
7. As a platform user, I want the recognition result to be saved to history, so that I can review previous uploaded cases.
8. As a platform user, I want to filter recognition history by disease class and date range, so that I can find related cases quickly.
9. As a platform user, I want to download a diagnosis ZIP report, so that I can keep original image, heatmap, result JSON, and Markdown report.
10. As a platform user, I want the dashboard to show disease recognition totals, so that I can understand current platform usage.
11. As a platform user, I want the dashboard to show common disease distribution, so that I can see high-frequency disease categories.
12. As a platform user, I want the dashboard to show recognition trends, so that I can observe changes over time.
13. As an agriculture analyst, I want to manage agriculture news sources, so that the monitoring content fits pest and disease scenarios.
14. As an agriculture analyst, I want to trigger manual collection, so that I can refresh recent agriculture information on demand.
15. As an agriculture analyst, I want collected articles to be analyzed by category and sentiment, so that public opinion and disease information can be monitored together.
16. As an agriculture analyst, I want disease keywords in articles to be matched to disease classes, so that image diagnosis and text intelligence share the same disease vocabulary.
17. As an agriculture analyst, I want disease-related articles to trigger alerts, so that high-risk information is surfaced.
18. As an agriculture analyst, I want WebSocket alerts to continue working, so that important disease warnings are pushed in real time.
19. As an agriculture analyst, I want to generate an agriculture monitoring report, so that disease recognition, news intelligence, and alerts are summarized together.
20. As an agriculture analyst, I want the report to include recent Top diseases, article sentiment, active alerts, and prevention suggestions, so that it can support decisions.
21. As an administrator, I want disease classes to be initialized from model metadata, so that database class ids match Python model outputs.
22. As an administrator, I want the old user login capability to remain usable or be adapted cleanly, so that system access remains manageable.
23. As a backend developer, I want Spring Boot to call the disease model through HTTP, so that Java does not need to load PyTorch weights.
24. As a backend developer, I want disease API failures to return readable messages, so that frontend users know whether the Python service is down.
25. As a backend developer, I want the database schema rebuilt for the new integrated domain, so that old table names do not constrain the agriculture business.
26. As a backend developer, I want MyBatis mappers to remain the persistence style, so that new modules match the current backend.
27. As a frontend developer, I want to directly modify the existing Vue routes and menu, so that the UI becomes one coherent agriculture platform.
28. As a frontend developer, I want Element Plus components to remain the main UI toolkit, so that new pages match the existing style.
29. As a model developer, I want project A model files to remain reusable, so that the trained disease model can be served without retraining.
30. As a project maintainer, I want clear rollback boundaries, so that integration can be reverted if it becomes too disruptive.

## Implementation Decisions

- 项目 B 是融合主项目，可以直接修改现有前端和后端文件。
- 不再坚持“项目 B 原有文件不动”的保守策略；允许改 Dashboard、App、router、api、Controller、Service、Mapper、配置和 README。
- 数据库按新业务重建，表结构以病虫害监测平台为中心，而不是在旧 `text_analysis` 表上做少量追加。
- 新数据库建议命名为 `pest_monitor_db`。
- 数据库初始化脚本应成为新的权威 schema；旧 `text_analysis` 初始化脚本可保留作参考或迁移前备份。
- 是否保留旧表取决于实现策略：
  - 如果需要最大程度复用现有后端逻辑，可在新库中重建兼容旧模块的表，再新增病害业务表。
  - 如果希望业务命名彻底统一，可重命名/重构旧表到农业语义表，但需要同步修改 Mapper 和 Service。
- 第一阶段建议采用“新库 + 兼容旧模块表 + 新增病害表”的低风险路线：既满足重建数据库，也降低一次性重构成本。
- 项目 A 的 `code/` 目录不再修改、不新增、不删除文件。
- 不再采用旧 plan 中“新增 `code/app/disease_api.py`”的方案。
- 项目 A 不应被 Java 直接调用模型权重；病害模型应通过独立 Python FastAPI 服务暴露能力。
- 病害识别 FastAPI 适配层应放在项目 B 的 Python 目录、融合项目的新服务目录，或作为外部独立服务；它可以只读加载项目 A 的 config、weights 和 metadata。
- 病害识别 FastAPI 建议运行在 `8001`，避免与项目 B 原文本分析 Python 服务 `8000` 冲突。
- Spring Boot 通过配置项读取病害识别服务地址，例如 `disease-api.base-url`。
- 病害类别种子数据来自项目 A 的类别映射和防治知识 JSON。
- 病害识别模型固定使用最新蒸馏后的学生模型：27 类 common mixed pretrained augmentation distill student。
- Python 病害识别服务启动时以只读方式加载：
  - config：`code/config/config_common_mixed_pretrained_aug.yaml`
  - weights：`code/outputs/common_mixed_pretrained_aug/weights/distill/best.pt`
  - class metadata：`code/data/common_class_indices.json`
  - treatment metadata：`code/data/common_treatment_guide.json`
- 模型权重固定为最新蒸馏学生权重，配置固定为 common mixed pretrained augmentation 配置。
- 数据库种子数据必须使用 27 类 common metadata，导入 `common_class_indices.json` 和 `common_treatment_guide.json`。
- 原始 38 类模型只作为历史实验结果写入文档和答辩材料，不进入本次项目 B 融合系统的在线推理链路。
- 数据库 schema 应保留 model version / class set 字段，记录当前识别记录来自 27 类 common mixed 蒸馏模型。
- Java 后端新增 Disease API Client，封装 HTTP 调用、超时、错误映射和响应 DTO。
- Java 后端新增 Disease Recognition Service，负责保存上传图片、调用 Python、写入识别记录、组装返回数据、生成导出 ZIP。
- Java 后端新增 Agriculture News/Monitor Service，复用或改造现有采集能力，将新闻源切换为农业病虫害相关来源。
- Java 后端扩展 LLM Service，增加农业综合报告 prompt。
- Java 后端扩展 Dashboard Service/Controller，使仪表盘聚合文本分析、病害识别、预警和报告数据。
- Vue 前端直接修改现有标题、侧边栏、路由和 Dashboard。
- Vue 前端新增病害识别、识别历史、农业舆情、综合报告页面。
- Vue 前端保留登录/JWT 体系，除非后续明确要求去掉登录。
- 导出 ZIP 可由 Java 侧实现，包含原图、Grad-CAM、Markdown、TXT、JSON。
- 所有文件上传路径、导出路径、病害 API 地址、数据库连接信息必须配置化。

## Proposed Database Scope

建议新库 `pest_monitor_db` 至少包含以下表：

1. `sys_user`：用户表，可复用项目 B 登录能力。
2. `data_source`：数据源表，语义改为农业新闻/舆情数据源。
3. `collection_task`：采集任务表。
4. `raw_text`：采集原文表。
5. `analysis_result`：文本分类与情感分析结果表。
6. `hot_topic`：热点关键词统计表。
7. `daily_stats`：每日统计快照表。
8. `sentiment_alert` 或统一后的 `alert_record`：预警记录表。
9. `llm_report`：LLM 报告表，增加报告类型区分。
10. `disease_class`：病害类别信息表。
11. `disease_record`：病害识别记录表。
12. `disease_alert`：病害相关预警表，或并入统一预警表。
13. `agri_news_article`：农业新闻文章表；也可以复用 `raw_text`，但需要字段支持原文 URL、来源、病害标签。

低风险建表建议：

- 保留 B 原有核心表名，保证旧模块少改。
- 新增 `disease_class`、`disease_record`、`disease_alert`。
- 将原 `data_source` 的种子数据替换为农业新闻源。
- 将 `llm_report.report_type` 用于区分 daily、chat、agriculture_monitor 等报告类型。

## Proposed Modules

### Python Disease Inference Service

职责：

- 加载最新 27 类 common mixed pretrained augmentation 蒸馏学生模型。
- 接收 base64 或 multipart 图片。
- 返回 Top-1、Top-3、症状、防治建议。
- 可选生成 Grad-CAM。
- 提供 health/classes/class detail 接口。

建议接口：

- `GET /health`
- `GET /classes`
- `GET /classes/{classId}`
- `POST /recognize`
- `POST /gradcam`

### Spring Boot Disease Module

职责：

- 接收前端病害识别请求。
- 校验图片。
- 保存上传原图。
- 调用 Python 病害识别服务。
- 保存识别记录。
- 查询历史/详情/统计。
- 导出 ZIP。

建议新增/修改：

- Disease API Client
- Disease Recognition Controller
- Disease Recognition Service
- Disease Class Mapper
- Disease Record Mapper
- Disease Alert Mapper
- Dashboard 扩展
- Alert 扩展

### Spring Boot Agriculture Intelligence Module

职责：

- 管理农业新闻源。
- 触发采集任务。
- 调用现有文本分析能力。
- 匹配病害关键词。
- 生成病害预警。
- 聚合数据给综合报告。

建议复用并改造：

- Collection Service
- Analysis Service
- Alert Service
- WebSocket Push Service
- LLM Service

### Vue Platform Module

职责：

- 将项目标题、菜单、页面文案统一为病虫害监测平台。
- 新增病害识别和识别历史页面。
- 改造仪表盘为农业病虫害监测驾驶舱。
- 新增农业舆情和综合报告页面。
- 保留原文本分析、批量分析、模型评估、AI 对话等功能入口。

建议新增/修改：

- App shell/menu/title/logo
- router
- API client
- Dashboard
- Disease Recognition view
- Disease History view
- Agriculture News view
- Agriculture Report view

## API Contract Draft

### Disease Recognition

`POST /api/disease/recognize`

请求：

```json
{
  "image": "data:image/jpeg;base64,...",
  "enableGradcam": true,
  "topK": 3
}
```

响应：

```json
{
  "top1": {
    "classId": 0,
    "nameZh": "苹果黑星病",
    "nameEn": "Apple Scab",
    "confidence": 0.91
  },
  "top3": [],
  "symptoms": "叶片出现...",
  "treatment": "防治建议...",
  "isHealthy": false,
  "gradcamImage": "data:image/png;base64,...",
  "recordId": 1001
}
```

### Disease History

- `GET /api/disease/history`
- `GET /api/disease/detail/{id}`
- `GET /api/disease/export/{id}`
- `GET /api/disease/stats`
- `GET /api/disease/classes`

### Agriculture Monitoring

- `GET /api/agri-news/sources`
- `POST /api/agri-news/sources`
- `PUT /api/agri-news/sources/{id}`
- `DELETE /api/agri-news/sources/{id}`
- `POST /api/agri-news/collect`
- `GET /api/agri-news/articles`

### Agriculture Report

- `POST /api/agri-report/generate`
- `GET /api/agri-report/history`
- `GET /api/agri-report/{id}`

## Testing Decisions

- 测试重点放在外部行为，而不是实现细节。
- Python 病害服务测试：
  - health 返回模型状态。
  - classes 返回类别列表。
  - recognize 对示例图片返回 Top-3 和防治建议。
  - gradcam 失败时不影响分类。
- Spring Boot 测试：
  - Disease API Client 能处理成功响应和服务不可用。
  - Disease Recognition Controller 能返回统一 Result。
  - Disease Recognition Service 能保存记录并生成统计。
  - Export ZIP 包含原图、JSON、Markdown、TXT、可选 Grad-CAM。
  - Dashboard 扩展字段存在且类型稳定。
  - LLM 农业报告在 LLM 不可用时能降级。
- Vue 测试/手动验收：
  - 登录后菜单可见。
  - 病害识别页面上传图片后展示结果。
  - Grad-CAM 开关可用。
  - 识别历史可分页筛选。
  - Dashboard 新增统计卡片和图表正常。
  - 综合报告 Markdown 正常渲染。
- 联调验收：
  - Java 后端、Python 文本分析、Python 病害识别、MySQL、Vue 全部启动后，完整业务流可跑通。

## Out of Scope

- Java 直接加载 PyTorch 模型。
- 重新训练植物病害模型。
- 重做项目 A 的训练流程。
- 第一阶段强制 Docker 化。
- 第一阶段实现复杂多租户或权限矩阵。
- 第一阶段实现生产级图片对象存储。
- 第一阶段实现 ONNX 推理。
- 第一阶段保证所有外部农业网站采集稳定可用。

## Further Notes

- 原 plan 中“项目 B 原有代码不动”的约束已经被用户修正：现在可以直接改项目 B。
- 原 plan 中“新建独立数据库不碰 B 原有数据库”的方向保留，但进一步明确为：数据库表需要按新融合系统重新建，不必受旧 schema 限制。
- 实施时建议先提交数据库 schema 和病害识别最小闭环，再逐步改造仪表盘、新闻监测和综合报告。
- 项目 A 模型侧保持只读服务化边界，避免把 PyTorch runtime 塞进 Java 进程，也避免继续改动项目 A 代码。
- 本次融合已经确定使用最新 27 类泛化增强蒸馏学生模型。数据库种子数据必须导入 `common_class_indices.json` 和 `common_treatment_guide.json`，不使用 38 类 `class_indices.json` 和 `treatment_guide.json` 作为在线系统类别表。
