# SSE 流式接口问题排查与修复总结

## 一、问题现象

前端调用 `/api/customer-service/chat/completion` 接口时，出现以下现象：
- 前端页面显示"向小哈 AI 智能客服询问"输入框，但没有任何响应
- 连接似乎已断开，但没有任何错误提示

## 二、问题排查过程

### 1. 检查 AI API 是否可用

添加了测试接口 `/customer-service/test`，使用同步方式调用 AI API，确认 API 配置正确且可用。

### 2. 对比正常接口与异常接口

对比 `ChatController`（正常工作）和 `AiCustomerServiceController`（异常）的代码：

**ChatController.java（正常）**：
```java
@PostMapping(value = "/completion", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
public Flux<AIResponse> chat(...) {
    // ...
    return chatClientRequestSpec
            .stream()
            .content()
            .mapNotNull(text -> AIResponse.builder().v(text).build());
}
```

**AiCustomerServiceController.java（异常）**：
```java
@PostMapping(value = "/chat/completion", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
public Flux<String> chat(...) {  // ← 声明为 Flux<String>
    // ...
    return chatClientRequestSpec
            .stream()
            .content()
            .mapNotNull(text -> AIResponse.builder().v(text).build()); // ← 返回 Flux<AIResponse>
}
```

### 3. 确认问题根因

方法声明返回类型是 `Flux<String>`，但实际返回的是 `Flux<AIResponse>`。

这导致序列化时：
- 声明 `Flux<String>`：SSE 会将 `AIResponse` 对象直接序列化为 `{"v":"xxx"}` JSON 格式
- 声明 `Flux<AIResponse>`：正确映射后以 JSON 格式返回

实际上无论哪种声明，SSE 都会根据 `MediaType.TEXT_EVENT_STREAM_VALUE` 进行序列化，但问题的关键在于 `AIResponse` 类是否能正确序列化。

## 三、问题根因

**返回值类型声明与方法实际返回类型不匹配**：

| 位置 | 代码 |
|------|------|
| 第 119 行声明 | `public Flux<String> chat(...)` |
| 第 148 行实际返回 | `Flux<AIResponse>` |

声明为 `Flux<String>` 但返回 `Flux<AIResponse>`，导致序列化行为不符合预期，前端无法正确解析响应数据。

## 四、修复方案

将 `AiCustomerServiceController` 第 119 行的方法声明修改为：

```java
public Flux<AIResponse> chat(@RequestBody @Validated AiCustomerServiceChatReqVO reqVO) {
```

## 五、修复后的代码

```java
@PostMapping(value = "/chat/completion", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
@ApiOperationLog(description = "AI 智能客服对话")
public Flux<AIResponse> chat(@RequestBody @Validated AiCustomerServiceChatReqVO reqVO) {
    // 构建 ChatModel
    ChatModel chatModel = OpenAiChatModel.builder()
            .openAiApi(OpenAiApi.builder()
                    .baseUrl(openAiBaseUrl)
                    .apiKey(openAiApiKey)
                    .build())
            .build();

    // 动态设置调用的模型名称、温度值
    ChatClient.ChatClientRequestSpec chatClientRequestSpec = ChatClient.create(chatModel)
            .prompt()
            .options(OpenAiChatOptions.builder()
                    .model(model)
                    .temperature(temperature)
                    .build())
            .user(reqVO.getMessage());

    // Advisor 集合
    List<Advisor> advisors = Lists.newArrayList();
    advisors.add(new CustomerServiceAdvisor(vectorStore));

    // 应用 Advisor 集合
    chatClientRequestSpec.advisors(advisors);

    // 流式输出
    return chatClientRequestSpec
            .stream()
            .content()
            .mapNotNull(text -> AIResponse.builder().v(text).build());
}
```

## 六、总结

| 项目 | 内容 |
|------|------|
| **问题** | 前端 SSE 流式接口无响应 |
| **根因** | 方法声明返回类型 `Flux<String>` 与实际返回 `Flux<AIResponse>` 不匹配 |
| **修复** | 将方法声明改为 `public Flux<AIResponse> chat(...)` |
| **关键** | 确保声明类型与实际返回类型一致，配合 `.mapNotNull(text -> AIResponse.builder().v(text).build())` 完成正确的 JSON 序列化 |

## 七、预防措施

1. 编写接口时确保声明类型与返回类型一致
2. 对 SSE 接口进行测试，验证流式输出格式是否正确
3. 使用与参考实现（如 `ChatController`）一致的代码模式