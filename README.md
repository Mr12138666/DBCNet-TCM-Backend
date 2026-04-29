# DiagnoAI —— 中医智能辨证推理后端

基于 Spring Boot 3 + Spring AI 的中医临床辨证论治与体质筛查智能推理服务，集成 DeepSeek 与阿里云 DashScope（通义千问）大语言模型，为 DBCNet-TCM 平台提供 AI 推理能力。

## 技术栈

| 类别 | 技术 | 版本 |
|------|------|------|
| 语言 | Java | 21 |
| 框架 | Spring Boot | 3.5.13 |
| AI 集成 | Spring AI (OpenAI 兼容) | 1.1.4 |
| Web | spring-boot-starter-web | — |
| 校验 | spring-boot-starter-validation | — |
| AOP | spring-boot-starter-aop | — |
| 日志 | Log4j2 | — |
| 数据库驱动 | PostgreSQL | — |
| 工具 | Lombok, Apache Commons Lang 3 | — |
| 构建 | Maven | — |

## 项目结构

```
src/main/java/com/diagnoai/
├── DiagnoAiSpringbootApplication.java    # 启动入口
├── project/
│   ├── aspect/
│   │   ├── ApiOperationLog.java          # API 日志注解
│   │   └── ApiOperationLogAspect.java    # AOP 切面：请求/响应日志 + 耗时统计
│   ├── config/
│   │   ├── CorsConfig.java               # 全局 CORS 配置
│   │   └── JacksonConfig.java            # Jackson 序列化配置（Java 8 时间支持 + 上海时区）
│   ├── constant/
│   │   └── DateConstants.java            # 日期格式化常量
│   ├── controller/
│   │   └── TcmDiagnosisController.java   # REST 控制器
│   ├── enums/
│   │   └── ResponseCodeEnum.java         # 统一错误码/响应码枚举
│   ├── exception/
│   │   ├── BaseExceptionInterface.java   # 异常接口
│   │   ├── BizException.java             # 业务异常
│   │   └── GlobalExceptionHandler.java   # 全局异常处理器
│   ├── model/vo/tcm/
│   │   ├── ClinicalInferenceRequest.java          # 临床辨证请求
│   │   ├── ClinicalInferenceResponse.java         # 临床辨证响应
│   │   └── ConstitutionScreeningResponse.java     # 体质筛查响应
│   ├── service/
│   │   ├── TcmDiagnosisService.java               # 服务接口
│   │   └── impl/
│   │       └── TcmDiagnosisServiceImpl.java       # 核心 AI 推理逻辑
│   └── utils/
│       ├── Response.java                # 统一 API 响应包装
│       └── JsonUtil.java                # JSON 工具类
```

## API 接口

所有接口前缀：`/v1`

### 1. 临床辨证推理

```
POST /v1/clinical/inference
```

根据患者主诉和四诊信息，由大模型进行中医辨证论治推理，输出证候标签、证据图谱和中药方剂。

**请求参数 (JSON Body):**

| 字段 | 类型 | 必填 | 说明 |
|------|------|------|------|
| `chiefComplaint` | String | 是 | 患者主诉 |
| `fourExaminationsNotes` | String | 否 | 四诊信息（望闻问切） |
| `locale` | String | 否 | 语言标签，默认 `zh-CN` |

**响应字段:**

| 字段 | 类型 | 说明 |
|------|------|------|
| `narrative` | String | 200-300 字辨证分析叙述 |
| `syndromeLabels` | String[] | 证候标签，如 `["肝郁脾虚", "气滞湿阻"]` |
| `evidenceGraph` | Object | 证据图谱 DAG（症状→证候→治法→方剂→中药） |
| `prescription` | Object | 中药方剂（方名、中药组成与剂量） |

**AI 模型:** DeepSeek (`deepseek-v4-flash`, temperature=0.3)

---

### 2. 体质筛查

```
POST /v1/constitution/screening
```

根据舌象图片和体质问卷，识别九种中医体质类型及其权重，并提供调养建议。

**请求参数 (multipart/form-data):**

| 字段 | 类型 | 必填 | 说明 |
|------|------|------|------|
| `tongue_image` | File | 否 | 舌象图片 |
| `questionnaire` | String | 是 | 体质评估问卷 JSON 字符串 |

**响应字段:**

| 字段 | 类型 | 说明 |
|------|------|------|
| `constitutionTypes` | Object[] | 9 种体质类型及 0-1 权重评分 |
| `narrative` | String | 150-250 字体质分析 |
| `cautions` | String[] | 2-3 条生活调养建议 |

**AI 模型:** 阿里云 DashScope (`qwen-omni-turbo`, temperature=0.3)，支持图文多模态输入

## 快速开始

### 环境要求

- JDK 21+
- Maven 3.8+
- PostgreSQL 数据库

### 配置

在 `src/main/resources/` 下创建 `application-dev.yml`，配置 LLM API 密钥与数据库连接：

```yaml
server:
  port: 8090

spring:
  ai:
    openai:
      api-key: ${DASHSCOPE_API_KEY}       # DashScope API Key
      base-url: https://dashscope.aliyuncs.com/compatible-mode
      chat:
        options:
          model: qwen-omni-turbo
  datasource:
    url: jdbc:postgresql://<host>:<port>/<database>
    username: <username>
    password: <password>

deepseek:
  api-key: ${DEEPSEEK_API_KEY}             # DeepSeek API Key
  base-url: https://api.deepseek.com

tcm:
  clinical:
    model: deepseek-v4-flash
    temperature: 0.3
  constitution:
    model: qwen-omni-turbo
    temperature: 0.3
```

> **安全提示:** `application-*.yml` 已被 `.gitignore` 排除，请勿将包含真实 API 密钥的配置文件提交至仓库。

### 运行

```bash
mvn spring-boot:run
```

服务启动后监听 `http://localhost:8090`。

### 接口调用示例

**临床辨证推理：**

```bash
curl -X POST http://localhost:8090/v1/clinical/inference \
  -H "Content-Type: application/json" \
  -d '{
    "chiefComplaint": "头痛眩晕，胸胁胀满，口苦咽干",
    "fourExaminationsNotes": "舌红苔黄，脉弦数。情志抑郁，失眠多梦。",
    "locale": "zh-CN"
  }'
```

**体质筛查：**

```bash
curl -X POST http://localhost:8090/v1/constitution/screening \
  -F "tongue_image=@/path/to/tongue.jpg" \
  -F 'questionnaire={"q1":"A","q2":"B"}'
```

## 核心设计

- **分层架构** — 清晰的 Controller → Service → Model 分层，职责明确
- **统一响应** — `Response<T>` 统一包装所有 API 返回结果（success / message / errorCode / data）
- **全局异常拦截** — `@ControllerAdvice` 集中处理业务异常、参数校验异常和通用异常
- **AOP 日志** — `@ApiOperationLog` 注解驱动，自动记录请求参数、执行耗时和响应结果
- **多模型编排** — 临床辨证与体质筛查分别走不同 LLM 供应商，可按功能独立切换模型
- **JSON 提取容错** — 兼容大模型返回的 markdown 代码块、裸代码块和原始 JSON 三种格式
