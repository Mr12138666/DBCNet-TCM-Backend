# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Project Overview

This is a Spring Boot 3.5.13 application (Java 21) that provides AI-powered chat and customer service functionality using Spring AI. The application integrates with multiple LLM providers (DeepSeek, OpenAI-compatible APIs like阿里云 DashScope, MiniMax) and uses PostgreSQL with PGvector for vector storage.

## Build & Run Commands

```bash
# Build
mvn clean package -DskipTests

# Run
mvn spring-boot:run

# Run with specific profile
mvn spring-boot:run -Dspring-boot.run.profiles=dev

# Run tests
mvn test

# Run single test class
mvn test -Dtest=MybatisPlusTests
```

## Architecture

### AI Integration Pattern (Advisors)

The project uses Spring AI's **Advisor pattern** to intercept and augment chat requests. Key advisors:

- **`NetworkSearchAdvisor`** - When enabled, searches the web via SearXNG and fetches content from result pages to provide context-aware responses with citations
- **`CustomerServiceAdvisor`** - Retrieves relevant documents from PGvector based on user query to provide context-aware customer service responses
- **`CustomChatMemoryAdvisor`** - Stores conversation history in PostgreSQL (last 50 messages) for context continuity
- **`CustomStreamLoggerAndMessage2DBAdvisor`** - Logs streaming responses and persists them to the database

### Event-Driven Markdown Processing

When a Markdown FAQ file is uploaded (`/customer-service/md/upload`):
1. File is saved to disk and metadata stored in `ai_customer_service_md_storage` table
2. An `AiCustomerServiceMdUploadedEvent` is published
3. `AiCustomerServiceMdUploadedListener` (async, using `eventTaskExecutor` thread pool) reads the file, converts it to documents, and stores embeddings in PGvector

### Data Flow for Chat

1. `ChatController` receives request and routes to appropriate AI provider based on model name
2. Advisors are applied in order (memory/retrieval first, then logging)
3. Streaming response is returned via `Flux<AIResponse>`

### Key Directories

- `project/advisor/` - Spring AI advisors for chat augmentation
- `project/service/` - Business logic services
- `project/controller/` - REST endpoints
- `project/domain/` - DO (Data Object) entities and MyBatis mappers
- `project/model/vo/` - Request/Response DTOs
- `project/event/` - Spring events for async processing
- `project/event/listener/` - Event listeners with `@Async` processing
- `project/reader/` - Markdown document readers for vector storage

### Database

- PostgreSQL with P6Spy driver (for SQL logging)
- PGvector extension for vector similarity search
- MyBatis Plus for ORM

### Configuration

Configuration is split across `application.yml` (base) and `application-dev.yml` (dev overrides). Key configs:
- `spring.ai.*` - AI provider API keys and endpoints
- `spring.datasource` - PostgreSQL connection
- `searxng.*` - SearXNG search service URL
- `customer-service.*` - Customer service model and temperature settings
- `okhttp.*` - HTTP client timeouts