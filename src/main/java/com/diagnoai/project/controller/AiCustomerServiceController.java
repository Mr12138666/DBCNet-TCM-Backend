package com.diagnoai.project.controller;

import com.diagnoai.project.advisor.CustomerServiceAdvisor;
import com.diagnoai.project.aspect.ApiOperationLog;
import com.diagnoai.project.enums.ResponseCodeEnum;
import com.diagnoai.project.model.AIResponse;
import com.diagnoai.project.model.vo.customerService.AiCustomerServiceChatReqVO;
import com.diagnoai.project.model.vo.customerService.DeleteMarkdownFileReqVO;
import com.diagnoai.project.model.vo.customerService.FindMarkdownFilePageListReqVO;
import com.diagnoai.project.model.vo.customerService.FindMarkdownFilePageListRspVO;
import com.diagnoai.project.model.vo.customerService.UpdateMarkdownFileReqVO;
import com.diagnoai.project.service.CustomerService;
import com.diagnoai.project.utils.PageResponse;
import com.diagnoai.project.utils.Response;
import com.google.common.collect.Lists;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.api.Advisor;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.openai.OpenAiChatModel;
import org.springframework.ai.openai.OpenAiChatOptions;
import org.springframework.ai.openai.api.OpenAiApi;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import reactor.core.publisher.Flux;

import java.util.List;

@RestController
@RequestMapping("/customer-service")
@Slf4j
public class AiCustomerServiceController {

    @Resource
    private CustomerService customerService;
    @Resource
    private VectorStore vectorStore;

    @Value("${spring.ai.openai.base-url}")
    private String openAiBaseUrl;
    @Value("${spring.ai.openai.api-key}")
    private String openAiApiKey;
    @Value("${customer-service.model}")
    private String model;
    @Value("${customer-service.temperature}")
    private Double temperature;

    /**
     * 问答 MD 文件上传
     * @param file
     * @return
     */
    @PostMapping(value = "/md/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public Response<?> uploadMarkdownFile(@RequestPart(value = "file", required = false) MultipartFile file) {
        return customerService.uploadMarkdownFile(file);
    }

    @PostMapping("/md/delete")
    @ApiOperationLog(description = "删除 Markdown 问答文件")
    public Response<?> deleteMarkdownFile(@RequestBody @Validated DeleteMarkdownFileReqVO deleteMarkdownFileReqVO) {
        return customerService.deleteMarkdownFile(deleteMarkdownFileReqVO);
    }

    @PostMapping("/md/list")
    @ApiOperationLog(description = "Markdown 问答文件分页查询")
    public PageResponse<FindMarkdownFilePageListRspVO> findMarkdownFilePageList(@RequestBody @Validated FindMarkdownFilePageListReqVO findMarkdownFilePageListReqVO) {
        return customerService.findMarkdownFilePageList(findMarkdownFilePageListReqVO);
    }

    @PostMapping("/md/update")
    @ApiOperationLog(description = "删除 Markdown 问答文件")
    public Response<?> updateMarkdownFile(@RequestBody @Validated UpdateMarkdownFileReqVO updateMarkdownFileReqVO) {
        return customerService.updateMarkdownFile(updateMarkdownFileReqVO);
    }

    /**
     * 测试 AI API 是否可用（临时接口，用于排查问题）
     */
    @GetMapping("/test")
    public Response<String> testApi() {
        try {
            ChatModel chatModel = OpenAiChatModel.builder()
                    .openAiApi(OpenAiApi.builder()
                            .baseUrl(openAiBaseUrl)
                            .apiKey(openAiApiKey)
                            .build())
                    .build();

            ChatClient chatClient = ChatClient.builder(chatModel).build();

            // 同步调用一次简单的测试
            String result = chatClient.prompt()
                    .options(OpenAiChatOptions.builder()
                            .model(model)
                            .temperature(temperature)
                            .build())
                    .user("你好，请回复'测试成功'")
                    .call()
                    .content();

            return Response.success(result);
        } catch (Exception e) {
            log.error("AI API 测试失败", e);
            return Response.fail(ResponseCodeEnum.SYSTEM_ERROR);
        }
    }

    /**
     * 流式对话
     * @return
     */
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
                .user(reqVO.getMessage()); // 用户提示词

        // Advisor 集合
        List<Advisor> advisors = Lists.newArrayList();
        advisors.add(new CustomerServiceAdvisor(vectorStore)); // 检索向量库，组合增强提示词

        // 应用 Advisor 集合
        chatClientRequestSpec.advisors(advisors);

        // 流式输出
        return chatClientRequestSpec
                .stream()
                .content()
                .mapNotNull(text -> AIResponse.builder().v(text).build());
    }

}
