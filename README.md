# Diagno AI - 智能AI对话系统

Diagno AI 是一个功能强大的前后端分离智能AI对话系统，基于 Spring AI 和 Vue3 构建，提供通用AI对话和AI智能客服两大核心功能。

## 项目简介

Diagno AI 主要功能：

- **通用AI对话**：支持 DeepSeek、阿里云 DashScope、MiniMax 等多种大语言模型，具备网络搜索增强能力
- **AI智能客服**：基于 RAG（检索增强生成）技术，支持上传 Markdown 格式的 FAQ 文档，实现智能客服问答
- **对话记忆**：自动保存对话历史，支持多轮对话上下文理解
- **流式响应**：支持 SSE 流式输出，实时展现 AI 生成内容
- **文档向量化**：异步将上传的 Markdown 文档向量化存储到 PGvector

## 技术栈

### 后端 (diagno-ai-springboot)

| 技术 | 版本 | 说明 |
|------|------|------|
| Spring Boot | 3.5.13 | 后端框架 |
| Java | 21 | 运行环境 |
| Spring AI | 1.1.4 | AI 集成框架 |
| PostgreSQL | - | 关系型数据库 |
| PGvector | - | 向量数据库扩展 |
| MyBatis Plus | 3.5.12 | ORM 框架 |
| Log4j2 | - | 日志框架 |

**AI 模型支持**：
- DeepSeek (deepseek-v3, deepseek-r1)
- 阿里云 DashScope (qwen-omni-turbo)
- MiniMax

### 前端 (xiaoha-ai-robot-vue3)

| 技术 | 版本 | 说明 |
|------|------|------|
| Vue | 3.5.13 | 前端框架 |
| Vite | 6.2.4 | 构建工具 |
| Ant Design Vue | 4.2.6 | UI 组件库 |
| Tailwind CSS | 4.1.8 | CSS 框架 |
| Pinia | 3.0.3 | 状态管理 |
| Vue Router | 4.5.1 | 路由管理 |
| Axios | 1.12.2 | HTTP 客户端 |

## 项目结构

```
diagno-ai-springboot/
├── src/main/java/com/diagnoai/
│   ├── DiagnoAiSpringbootApplication.java    # 应用入口
│   └── project/
│       ├── advisor/                          # Spring AI 顾问类
│       │   ├── CustomChatMemoryAdvisor.java          # 对话记忆
│       │   ├── CustomStreamLoggerAndMessage2DBAdvisor.java  # 流式日志与持久化
│       │   ├── CustomerServiceAdvisor.java            # 客服检索增强
│       │   └── NetworkSearchAdvisor.java              # 网络搜索增强
│       ├── config/                           # 配置类
│       │   ├── AsyncEventConfig.java                 # 异步事件配置
│       │   └── ThreadPoolConfig.java                 # 线程池配置
│       ├── controller/                       # 控制器
│       │   ├── AiCustomerServiceController.java      # AI客服API
│       │   ├── AiController.java                     # 直接AI调用
│       │   └── ChatController.java                   # 对话API
│       ├── domain/                           # 数据对象
│       │   ├── dos/                          # 数据实体
│       │   └── mapper/                       # MyBatis映射器
│       ├── enums/                            # 枚举类
│       ├── event/                            # 事件
│       │   ├── AiCustomerServiceMdUploadedEvent.java  # Markdown上传事件
│       │   └── listener/                     # 事件监听器
│       ├── exception/                         # 异常处理
│       ├── model/vo/                         # 请求/响应DTO
│       ├── reader/                           # 文档读取器
│       └── service/                          # 业务服务
├── src/main/resources/
│   ├── application.yml                       # 基础配置
│   └── application-dev.yml                    # 开发环境配置
└── pom.xml                                    # Maven依赖

xiaoha-ai-robot-vue3/
├── src/
│   ├── api/                                  # API接口
│   │   ├── chat.js                           # 对话相关API
│   │   └── customerService.js                 # 客服相关API
│   ├── assets/                               # 静态资源
│   ├── components/                           # 公共组件
│   │   ├── ChatInputBox.vue                   # 聊天输入框
│   │   ├── LoadingDots.vue                    # 加载动画
│   │   ├── Sidebar.vue                        # 侧边栏
│   │   ├── StreamMarkdownRender.vue            # 流式Markdown渲染
│   │   └── SvgIcon.vue                        # SVG图标
│   ├── layouts/                              # 布局组件
│   ├── stores/                               # Pinia状态
│   │   └── chatStore.js                      # 聊天状态管理
│   ├── views/                                # 页面
│   │   ├── Index.vue                          # 首页
│   │   ├── ChatPage.vue                       # AI对话页
│   │   └── CustomerServiceChatPage.vue        # 智能客服页
│   ├── router/index.js                       # 路由配置
│   ├── axios.js                              # Axios配置
│   ├── main.js                               # 应用入口
│   └── App.vue                               # 根组件
├── vite.config.js                           # Vite配置
└── package.json                              # NPM依赖
```

## 核心架构

### AI 集成模式（Advisor 链）

项目采用 Spring AI 的 Advisor 模式实现请求拦截和处理，采用职责链模式：

```
用户请求 → [NetworkSearchAdvisor] → [CustomerServiceAdvisor] → [CustomChatMemoryAdvisor] → LLM → [CustomStreamLoggerAndMessage2DBAdvisor] → 响应
```

| Advisor | 顺序 | 功能 |
|---------|------|------|
| NetworkSearchAdvisor | 1 | 开启时通过 SearXNG 搜索网络，结果作为上下文注入提示词 |
| CustomerServiceAdvisor | 1 | 从 PGvector 检索相关文档，提供客服问答上下文 |
| CustomChatMemoryAdvisor | 2 | 从数据库加载最近50条对话历史，维护多轮对话 |
| CustomStreamLoggerAndMessage2DBAdvisor | 99 | 记录流式响应日志，响应完成后持久化消息到数据库 |

### 事件驱动文档处理

当上传 Markdown FAQ 文件时：

```
上传文件 → 保存到磁盘 + 记录元数据 → 发布事件 → [异步处理]
                                                            ↓
                                                   读取文件内容
                                                            ↓
                                                   转换为向量
                                                            ↓
                                                   存储到PGvector
                                                            ↓
                                                   更新状态为完成
```

### 线程池配置

| 线程池 | 核心线程 | 最大线程 | 队列 | 用途 |
|--------|----------|----------|------|------|
| eventTaskExecutor | 5 | 10 | 50 | 事件处理 |
| httpRequestExecutor | 50 | 200 | 1000 | HTTP请求（IO密集） |
| resultProcessingExecutor | CPU核数 | 2倍核数 | 200 | 结果处理（CPU密集） |

## API 接口

### 对话接口 (ChatController)

| 接口 | 方法 | 说明 |
|------|------|------|
| `/chat/new` | POST | 创建新对话 |
| `/chat/completion` | POST | 流式对话（SSE） |
| `/chat/message/list` | POST | 获取对话消息列表 |
| `/chat/list` | POST | 获取对话列表 |
| `/chat/summary/rename` | POST | 重命名对话摘要 |
| `/chat/delete` | POST | 删除对话 |

### 智能客服接口 (AiCustomerServiceController)

| 接口 | 方法 | 说明 |
|------|------|------|
| `/customer-service/md/upload` | POST | 上传Markdown FAQ文件 |
| `/customer-service/md/delete` | POST | 删除FAQ文件 |
| `/customer-service/md/list` | POST | 分页查询FAQ文件列表 |
| `/customer-service/md/update` | POST | 更新FAQ文件备注 |
| `/customer-service/chat/completion` | POST | 智能客服流式对话 |
| `/customer-service/test` | GET | 测试AI API可用性 |

### 直接AI接口 (AiController)

| 接口 | 方法 | 说明 |
|------|------|------|
| `/ai/generate` | POST | DeepSeek 非流式对话 |
| `/ai/generateStream` | POST | DeepSeek 流式对话 |

## 数据库表结构

### t_chat - 对话表

| 字段 | 类型 | 说明 |
|------|------|------|
| id | BIGINT | 主键 |
| uuid | VARCHAR | 对话唯一标识 |
| summary | VARCHAR | 对话摘要 |
| create_time | DATETIME | 创建时间 |
| update_time | DATETIME | 更新时间 |

### t_chat_message - 消息表

| 字段 | 类型 | 说明 |
|------|------|------|
| id | BIGINT | 主键 |
| chat_uuid | VARCHAR | 对话UUID |
| content | TEXT | 消息内容 |
| role | VARCHAR | 角色（user/assistant） |
| create_time | DATETIME | 创建时间 |

### t_ai_customer_service_md_storage - 客服文档表

| 字段 | 类型 | 说明 |
|------|------|------|
| id | BIGINT | 主键 |
| original_file_name | VARCHAR | 原始文件名 |
| new_file_name | VARCHAR | 新文件名 |
| file_path | VARCHAR | 文件路径 |
| file_size | BIGINT | 文件大小 |
| status | VARCHAR | 状态（PENDING/VECTORIZING/COMPLETED/FAILED） |
| remark | VARCHAR | 备注 |
| create_time | DATETIME | 创建时间 |
| update_time | DATETIME | 更新时间 |

## 配置说明

### application-dev.yml 主要配置

```yaml
spring:
  ai:
    # 阿里云 DashScope (OpenAI兼容)
    openai:
      base-url: https://dashscope.aliyuncs.com/compatible-mode/v1
      api-key: xxx
    # DeepSeek
    deepseek:
      base-url: https://api.deepseek.com
      api-key: xxx
    # MiniMax
    minimax:
      base-url: https://api.minimax.chat
      api-key: xxx
    # PGvector 向量存储
    vectorstore:
      pgvector:
        index-type: HNSW
        distance-type: COSINE_DISTANCE
        dimensions: 1536

spring.datasource:
  url: jdbc:postgresql://localhost:5432/robot
  username: postgres
  password: xxx

# SearXNG 网络搜索服务
searxng:
  base-url: http://localhost:18888

# 智能客服配置
customer-service:
  model: qwen-omni-turbo
  storage-path: /path/to/md/files

# HTTP客户端超时
okhttp:
  connect-timeout: 30
  read-timeout: 60
  write-timeout: 30
```

## 构建与运行

### 前置条件

- JDK 21+
- Maven 3.8+
- Node.js 18+
- PostgreSQL 15+ (需启用 pgvector 扩展)

### 数据库初始化

```sql
-- 创建数据库
CREATE DATABASE robot;

-- 启用 pgvector 扩展
CREATE EXTENSION IF NOT EXISTS vector;

-- 或使用 pgvector 官方镜像
docker run -d -p 5432:5432 -e POSTGRES_DB=robot -e POSTGRES_PASSWORD=xxx ankane/pgvector
```

### 后端启动

```bash
# 克隆项目后进入后端目录
cd diagno-ai-springboot

# 构建项目（跳过测试）
mvn clean package -DskipTests

# 运行项目（使用dev配置）
mvn spring-boot:run

# 或运行打包后的jar
java -jar target/diagno-ai-springboot-0.0.1-SNAPSHOT.jar
```

### 前端启动

```bash
# 进入前端目录
cd xiaoha-ai-robot-vue3

# 安装依赖
npm install

# 开发模式启动
npm run dev

# 生产环境构建
npm run build
```

前端开发服务器会在 `http://localhost:5173` 启动，并通过 Vite 代理将 `/api/*` 请求转发到后端 `http://localhost:8090`。

### Docker 部署（可选）

```bash
# 后端 Docker 构建
docker build -t diagno-ai-springboot .

# 运行
docker run -d -p 8090:8090 \
  -e SPRING_PROFILES_ACTIVE=dev \
  diagno-ai-springboot
```

## 使用指南

### 1. 通用AI对话

1. 访问首页，选择AI模型（DeepSeek-V3 / DeepSeek-R1）
2. 可选：开启网络搜索，AI将实时搜索网络补充回答
3. 输入问题，AI将以流式方式响应
4. 对话自动保存，可在左侧边栏查看历史

### 2. 智能客服

1. 进入智能客服页面
2. 点击右侧设置按钮，管理FAQ文档
3. 上传 Markdown 格式的问答文档
4. 文档将异步向量化处理（状态：处理中 → 完成）
5. 用户提问时，AI基于检索到的相关文档进行回答

### Markdown FAQ 文件格式

```markdown
# 常见问题

## 如何重置密码？
点击登录页的"忘记密码"链接，输入注册邮箱，收到邮件后按指引重置。

## 如何联系客服？
您可以通过以下方式联系我们：
- 邮箱：support@example.com
- 电话：400-xxx-xxxx

## 退款政策
我们支持7天内无理由退款，具体条款请参阅《退款协议》。
```

## 项目亮点

1. **多模型支持**：灵活切换不同AI服务提供商
2. **RAG 检索增强**：基于向量相似度检索，提供精准的客服问答
3. **流式响应**：SSE技术实现实时流式输出
4. **异步处理**：事件驱动架构，文档向量化不阻塞主流程
5. **对话记忆**：持久化对话历史，支持多轮上下文理解
6. **网络搜索**：SearXNG 集成，AI可获取实时网络信息
7. **职责链模式**：Advisor 链式处理，扩展性强

## 开发指南

### 添加新的 AI 模型

1. 在 `pom.xml` 添加对应的 Spring AI starter
2. 在 `application-dev.yml` 配置 API 地址和密钥
3. 在 `ChatController` 或 `AiController` 添加新的端点

### 自定义 Advisor

1. 实现 `org.springframework.ai.chat.client.advisor.AdvisedSystemUserMessageResolver` 接口
2. 使用 `@Order` 注解指定执行顺序
3. 在请求处理链中拦截或增强 prompt/response

### 添加新的事件监听

1. 创建 `SpringApplicationEvent` 子类
2. 创建监听器类，使用 `@Async` 和 `@EventListener`
3. 在 `AsyncEventConfig` 中配置线程池

## License

MIT License
