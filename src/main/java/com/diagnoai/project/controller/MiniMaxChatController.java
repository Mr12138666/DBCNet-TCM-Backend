package com.diagnoai.project.controller;


import jakarta.annotation.Resource;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.minimax.MiniMaxChatModel;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;

/**
 * @description:
 * @author: Sunrise_Jay
 * @email: sunrise_jay@yeah.net
 * @date: 2026/4/1 15:07
 */

@RestController
@RequestMapping("/ai-minimax")
public class MiniMaxChatController {
    @Resource
    private MiniMaxChatModel miniMaxChatModel;
    @GetMapping("/generate")
    public String generate(@RequestParam(value = "message",defaultValue = "你是谁？")String message){
        return miniMaxChatModel.call(message);

    }

    @GetMapping(value = "/generateStream",produces = "text/html;charset=utf-8")
    public Flux<String> generateStream(@RequestParam(value = "message",defaultValue = "你是谁？")String message){
        Prompt prompt = new Prompt(new UserMessage(message));
        return miniMaxChatModel.stream(prompt)
                .mapNotNull(chatResponse -> chatResponse.getResult().getOutput().getText());
    }



}
