package com.diagnoai.project.service.impl;

import com.diagnoai.project.enums.ResponseCodeEnum;
import com.diagnoai.project.exception.BizException;
import com.diagnoai.project.model.vo.tcm.ClinicalInferenceRequest;
import com.diagnoai.project.model.vo.tcm.ClinicalInferenceResponse;
import com.diagnoai.project.model.vo.tcm.ConstitutionScreeningResponse;
import com.diagnoai.project.service.TcmDiagnosisService;
import com.diagnoai.project.utils.JsonUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.openai.OpenAiChatModel;
import org.springframework.ai.openai.OpenAiChatOptions;
import org.springframework.ai.openai.api.OpenAiApi;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.stereotype.Service;
import org.springframework.util.MimeTypeUtils;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
@Slf4j
public class TcmDiagnosisServiceImpl implements TcmDiagnosisService {

    @Value("${spring.ai.openai.base-url}")
    private String dashScopeBaseUrl;

    @Value("${spring.ai.openai.api-key}")
    private String dashScopeApiKey;

    @Value("${spring.ai.deepseek.base-url}")
    private String deepseekBaseUrl;

    @Value("${spring.ai.deepseek.api-key}")
    private String deepseekApiKey;

    @Value("${tcm.clinical.model:deepseek-chat}")
    private String clinicalModel;

    @Value("${tcm.clinical.temperature:0.3}")
    private Double clinicalTemperature;

    @Value("${tcm.constitution.model:qwen-omni-turbo}")
    private String constitutionModel;

    @Value("${tcm.constitution.temperature:0.3}")
    private Double constitutionTemperature;

    private static final String CLINICAL_SYSTEM_PROMPT = """
            你是一位资深中医临床专家，擅长辨证论治。请根据患者的主诉和四诊信息进行分析，并以如下JSON格式返回（注意：所有字段必须填写，不能为null）：

            {
              "narrative": "200-300字的辨证分析叙述",
              "syndromeLabels": ["证型1", "证型2"],
              "evidenceGraph": {
                "nodes": [
                  {"id": "s1", "label": "脘腹胀满", "role": "symptom"},
                  {"id": "s2", "label": "情志不畅", "role": "symptom"},
                  {"id": "sy1", "label": "肝郁脾虚", "role": "syndrome"},
                  {"id": "f1", "label": "逍遥散化裁", "role": "formula"},
                  {"id": "h1", "label": "柴胡", "role": "herb"},
                  {"id": "h2", "label": "白术", "role": "herb"}
                ],
                "edges": [
                  {"source": "s1", "target": "sy1", "relation": "合参"},
                  {"source": "s2", "target": "sy1", "relation": "合参"},
                  {"source": "sy1", "target": "f1", "relation": "立法"},
                  {"source": "f1", "target": "h1", "relation": "臣"},
                  {"source": "f1", "target": "h2", "relation": "佐"}
                ]
              },
              "prescription": {
                "title": "逍遥散化裁",
                "sealNumber": "柒",
                "lines": [
                  {"herb": "柴胡", "dosage": "9g"},
                  {"herb": "白术", "dosage": "12g"}
                ]
              }
            }

            重要规则：
            - 每个node的role必填，取值：symptom / syndrome / formula / herb
            - 每条edge的source必须对应某个symptom/syndrome/formula节点的id，target必须对应syndrome/formula/herb节点的id，relation必填
            - sealNumber随机取"壹"到"拾"之间的中文数字
            - 只返回JSON，不要包含```json```代码块或其他文字
            """;

    private static final String CONSTITUTION_SYSTEM_PROMPT = """
            你是一位中医体质学专家。请根据提供的舌象和体质问卷答案进行体质辨识。

            九种标准体质类型：
            - 平和质(code:pinghe)、气虚质(code:qixu)、阳虚质(code:yangxu)
            - 阴虚质(code:yinxu)、痰湿质(code:tanshi)、湿热质(code:shire)
            - 血瘀质(code:xueyu)、气郁质(code:qiyu)、特禀质(code:tebing)

            请给出每种体质的评分（0~1之间，所有评分总和为1），并给出150-250字的体质分析叙述和2-3条注意事项。

            请严格返回JSON，不要包含```json```代码块，不要有额外说明文字。格式如下：
            {"constitutionTypes":[{"code":"pinghe","label":"平和质","score":0.35},{"code":"qixu","label":"气虚质","score":0.25},...],"narrative":"...","cautions":["...","..."]}
            """;

    private static final Pattern JSON_PATTERN = Pattern.compile(
            "\\{[\\s\\S]*\\}", Pattern.MULTILINE);

    @Override
    public ClinicalInferenceResponse clinicalInference(ClinicalInferenceRequest request) {
        String userMessage = buildClinicalUserMessage(request);
        log.info("临床辨证推理请求，主诉长度：{}", request.getChiefComplaint().length());

        ChatModel chatModel = buildDeepSeekChatModel();
        ChatClient chatClient = ChatClient.builder(chatModel).build();

        try {
            String aiResponse = chatClient.prompt()
                    .options(OpenAiChatOptions.builder()
                            .model(clinicalModel)
                            .temperature(clinicalTemperature)
                            .build())
                    .system(CLINICAL_SYSTEM_PROMPT)
                    .user(userMessage)
                    .call()
                    .content();

            log.info("AI 辨证响应长度：{}", aiResponse != null ? aiResponse.length() : 0);
            String json = extractJson(aiResponse);
            return JsonUtil.parseObject(json, ClinicalInferenceResponse.class);
        } catch (BizException e) {
            throw e;
        } catch (Exception e) {
            log.error("临床辨证推理失败", e);
            throw new BizException(ResponseCodeEnum.AI_INFERENCE_FAILED);
        }
    }

    @Override
    public ConstitutionScreeningResponse constitutionScreening(
            MultipartFile tongueImage, String questionnaireJson) {
        log.info("体质筛查请求，图片：{}，问卷长度：{}",
                tongueImage != null ? tongueImage.getOriginalFilename() : "无",
                questionnaireJson != null ? questionnaireJson.length() : 0);

        ChatModel chatModel = buildDashScopeChatModel();
        ChatClient chatClient = ChatClient.builder(chatModel).build();

        try {
            var promptBuilder = chatClient.prompt()
                    .options(OpenAiChatOptions.builder()
                            .model(constitutionModel)
                            .temperature(constitutionTemperature)
                            .build())
                    .system(CONSTITUTION_SYSTEM_PROMPT);

            // 使用多模态消息：文本 + 可选图片
            promptBuilder.user(userSpec -> {
                userSpec.text("问卷答案：" + questionnaireJson);
                if (tongueImage != null && !tongueImage.isEmpty()) {
                    try {
                        byte[] imageBytes = tongueImage.getBytes();
                        String contentType = tongueImage.getContentType();
                        if (contentType == null) {
                            contentType = "image/jpeg";
                        }
                        userSpec.media(
                                MimeTypeUtils.parseMimeType(contentType),
                                new ByteArrayResource(imageBytes));
                        log.info("已附舌象图片：{}，大小：{}bytes，类型：{}",
                                tongueImage.getOriginalFilename(),
                                imageBytes.length, contentType);
                    } catch (Exception e) {
                        log.warn("舌象图片处理失败，仅使用文本进行体质分析", e);
                    }
                }
            });

            String aiResponse = promptBuilder.call().content();

            log.info("AI 体质分析响应长度：{}", aiResponse != null ? aiResponse.length() : 0);
            String json = extractJson(aiResponse);
            return JsonUtil.parseObject(json, ConstitutionScreeningResponse.class);
        } catch (BizException e) {
            throw e;
        } catch (Exception e) {
            log.error("体质筛查失败", e);
            throw new BizException(ResponseCodeEnum.AI_INFERENCE_FAILED);
        }
    }

    /**
     * 构建 DeepSeek ChatModel（OpenAI 兼容接口）
     */
    private ChatModel buildDeepSeekChatModel() {
        return OpenAiChatModel.builder()
                .openAiApi(OpenAiApi.builder()
                        .baseUrl(deepseekBaseUrl)
                        .apiKey(deepseekApiKey)
                        .build())
                .build();
    }

    /**
     * 构建 DashScope ChatModel（OpenAI 兼容接口，支持多模态）
     */
    private ChatModel buildDashScopeChatModel() {
        return OpenAiChatModel.builder()
                .openAiApi(OpenAiApi.builder()
                        .baseUrl(dashScopeBaseUrl)
                        .apiKey(dashScopeApiKey)
                        .build())
                .build();
    }

    /**
     * 构建临床辨证的用户消息
     */
    private String buildClinicalUserMessage(ClinicalInferenceRequest request) {
        StringBuilder sb = new StringBuilder();
        sb.append("主诉：").append(request.getChiefComplaint());
        if (StringUtils.hasText(request.getFourExaminationsNotes())) {
            sb.append("\n四诊记录：").append(request.getFourExaminationsNotes());
        }
        return sb.toString();
    }

    /**
     * 从 AI 返回中提取 JSON 字符串。
     * 处理三种情况：纯 JSON、```json```代码块包裹、前后有说明文字。
     */
    private String extractJson(String aiResponse) {
        if (aiResponse == null || aiResponse.isBlank()) {
            throw new BizException(ResponseCodeEnum.AI_INFERENCE_FAILED);
        }

        String trimmed = aiResponse.trim();

        // 1. 尝试提取 ```json ... ``` 代码块
        int jsonBlockStart = trimmed.indexOf("```json");
        if (jsonBlockStart >= 0) {
            int contentStart = trimmed.indexOf('\n', jsonBlockStart) + 1;
            int contentEnd = trimmed.indexOf("```", contentStart);
            if (contentEnd > contentStart) {
                return trimmed.substring(contentStart, contentEnd).trim();
            }
        }

        // 2. 尝试提取 ``` ... ``` 通用代码块
        int blockStart = trimmed.indexOf("```");
        if (blockStart >= 0) {
            int contentStart = trimmed.indexOf('\n', blockStart) + 1;
            int contentEnd = trimmed.indexOf("```", contentStart);
            if (contentEnd > contentStart) {
                return trimmed.substring(contentStart, contentEnd).trim();
            }
        }

        // 3. 使用正则找到最外层花括号
        Matcher m = JSON_PATTERN.matcher(trimmed);
        if (m.find()) {
            return m.group();
        }

        throw new BizException(ResponseCodeEnum.AI_RESPONSE_PARSE_FAILED);
    }
}
