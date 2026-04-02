package com.diagnoai.project.controller;

import jakarta.annotation.Resource;
import org.apache.commons.lang3.StringUtils;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.deepseek.DeepSeekAssistantMessage;
import org.springframework.ai.deepseek.DeepSeekChatModel;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;

import java.util.Objects;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * @description:
 * @author: Sunrise_Jay
 * @email: sunrise_jay@yeah.net
 * @date: 2026/4/1 15:14
 */
@RestController
@RequestMapping("/v1/ai")
public class DeepSeekR1Controller {
    @Resource
    DeepSeekChatModel deepSeekChatModel;

    @GetMapping(value = "/generateStream" , produces = "text/html;charset=utf-8")
    public Flux<String> generateStream(@RequestParam(value = "message",defaultValue = "你是谁？") String message) {
        Prompt prompt = new Prompt(new UserMessage(message));
        AtomicBoolean needSeparator = new AtomicBoolean(true);

        return deepSeekChatModel.stream(prompt)
                .mapNotNull(chatResponse -> {
                    //获取响应token
                    DeepSeekAssistantMessage deepSeekAssistantMessage = (DeepSeekAssistantMessage) chatResponse.getResult().getOutput();
                    //从响应token里获取推理内容
                    String reasoningContent = deepSeekAssistantMessage.getReasoningContent();
                    //从响应token里获取推理结束后的正式回答内容
                    String text = deepSeekAssistantMessage.getText();

                    //判断是否是正式回答
                    boolean isTextResponse = false;


                    String rawContent;
                    if(Objects.isNull(text)){
                        rawContent = reasoningContent;
                    }else{
                        rawContent = text;
                        isTextResponse = true;
                    }
                    //处理换行
                    String processed = StringUtils.isNotBlank(rawContent) ? rawContent.replace("\n", "<br>") : rawContent;

                    //正式回答内容之前，添加一个分割线
                    if(isTextResponse && needSeparator.compareAndSet(true, false)){
                        processed = "<hr>" + processed;
                    }

                    return processed;
                });
    }
}
