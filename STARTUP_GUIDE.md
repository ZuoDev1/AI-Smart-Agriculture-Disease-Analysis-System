# 智慧农业病害系统启动说明

## 1. 进入项目目录

```bat
cd /d F:\F\F\xxq6\AIModel-test\wenben
```

## 2. 启动前确认

需要先保证 MySQL 已启动：

- 端口：`3306`
- 数据库：`pest_monitor_db`
- 用户名：`root`
- 密码：`123456`

如果要用 Docker 只启动 MySQL：

```bat
cd /d F:\F\F\xxq6\AIModel-test\wenben
docker compose up -d mysql
```

另外确认项目 A 的蒸馏学生模型文件存在：

```text
F:\F\F\xxq6\code\outputs\common_mixed_pretrained_aug\weights\distill\best.pt
```

## 3. 一键启动全部服务

推荐直接运行：

```bat
cd /d F:\F\F\xxq6\AIModel-test\wenben
start.bat
```

该脚本会启动：

| 服务 | 端口 | 地址 |
| --- | --- | --- |
| Python 文本研判 ML | `8000` | `http://localhost:8000/health` |
| Python 病害识别 API | `8001` | `http://127.0.0.1:8001/health` |
| Java Spring Boot 后端 | `8080` | `http://localhost:8080/actuator/health` |
| Vue 前端 | `5173` | `http://localhost:5173` |

启动完成后浏览器访问：

```text
http://localhost:5173
```

## 4. 分别启动服务

如果一键脚本失败，可以按顺序手动启动。

### 4.1 文本研判 ML 服务

```bat
cd /d F:\F\F\xxq6\AIModel-test\wenben\python\ml
..\.venv\Scripts\python.exe main.py
```

### 4.2 病害识别 API

```bat
cd /d F:\F\F\xxq6\AIModel-test\wenben\python
F:\F\F\xxq6\AIModel-test\wenben\python\.venv\Scripts\python.exe disease\disease_api.py --host 127.0.0.1 --port 8001
```

### 4.3 Java 后端

```bat
cd /d F:\F\F\xxq6\AIModel-test\wenben\java
mvn spring-boot:run
```

### 4.4 Vue 前端

```bat
cd /d F:\F\F\xxq6\AIModel-test\wenben\vue
npm run dev
```

## 5. 停止全部服务

推荐运行：

```bat
cd /d F:\F\F\xxq6\AIModel-test\wenben
stop-all.bat
```

如果脚本无效，可以直接按端口停止：

```powershell
$ports = @(5173,8080,8001,8000)
foreach ($port in $ports) {
  Get-NetTCPConnection -LocalPort $port -State Listen -ErrorAction SilentlyContinue |
    Select-Object -ExpandProperty OwningProcess -Unique |
    ForEach-Object { Stop-Process -Id $_ -Force -ErrorAction SilentlyContinue }
}
```

## 6. 常见问题

### Python ML 服务未启动

先检查：

```text
http://localhost:8000/health
```

正常应返回 `model_loaded: true`。

### 病害识别服务未启动

检查：

```text
http://127.0.0.1:8001/health
```

正常应显示模型名 `mobilevit_s_common_mixed_distill`。

### Java 后端启动失败

优先检查 MySQL 是否启动、`application.yml` 中账号密码是否正确。

### Vue 页面打不开

检查：

```bat
cd /d F:\F\F\xxq6\AIModel-test\wenben\vue
npm install
npm run dev
```
