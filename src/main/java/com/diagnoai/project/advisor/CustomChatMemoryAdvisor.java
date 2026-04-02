package com.diagnoai.project.advisor;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.diagnoai.project.domain.dos.ChatMessageDO;
import com.diagnoai.project.domain.mapper.ChatMessageMapper;
import com.diagnoai.project.model.vo.chat.AiChatReqVO;
import com.diagnoai.project.service.ChatService;
import com.google.common.collect.Lists;
import jakarta.annotation.Resource;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClientRequest;
import org.springframework.ai.chat.client.ChatClientResponse;
import org.springframework.ai.chat.client.advisor.api.StreamAdvisor;
import org.springframework.ai.chat.client.advisor.api.StreamAdvisorChain;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.MessageType;
import org.springframework.ai.chat.messages.UserMessage;
import reactor.core.publisher.Flux;

import java.util.Comparator;
import java.util.List;
import java.util.Objects;

/**
 * @description:
 * @author: Sunrise_Jay
 * @email: sunrise_jay@yeah.net
 * @date: 2026/4/2 17:46
 */
@AllArgsConstructor
@Slf4j
public class CustomChatMemoryAdvisor implements StreamAdvisor{
    public final ChatMessageMapper chatMessageMapper;
    public final AiChatReqVO aiChatReqVO;
    public final int limit;


    @Override
    public Flux<ChatClientResponse> adviseStream(ChatClientRequest chatClientRequest, StreamAdvisorChain streamAdvisorChain) {

        log.info("聊天记忆Advisor");
        String chatUuid = aiChatReqVO.getChatId();

        List<ChatMessageDO> messages = chatMessageMapper.selectList(Wrappers.<ChatMessageDO>lambdaQuery()
                .eq(ChatMessageDO::getChatUuid, chatUuid)
                .orderByDesc(ChatMessageDO::getCreateTime)
                .last(String.format(" limit %d", limit)));

        List<ChatMessageDO> sortedMessages = messages.stream()
                .sorted(Comparator.comparing(ChatMessageDO::getCreateTime))
                .toList();
        List<Message> messageList = Lists.newArrayList();

        for (ChatMessageDO chatMessageDO : sortedMessages) {
            String type = chatMessageDO.getRole();
            if(Objects.equals(type, MessageType.USER.getValue())){
                Message userMessage = new UserMessage(chatMessageDO.getContent());
                messageList.add(userMessage);
            } else if (Objects.equals(type, MessageType.ASSISTANT.getValue())) { // AI 助手消息
                Message assistantMessage = new AssistantMessage(chatMessageDO.getContent());
                messageList.add(assistantMessage);
            }
        }
        // 除了记忆消息，还需要添加当前用户消息
        messageList.addAll(chatClientRequest.prompt().getInstructions());

        // 构建一个新的 ChatClientRequest 请求对象
        ChatClientRequest processedChatClientRequest = chatClientRequest
                .mutate()
                .prompt(chatClientRequest.prompt().mutate().messages(messageList).build())
                .build();

        return streamAdvisorChain.nextStream(processedChatClientRequest);
    }

    @Override
    public String getName() {
        return this.getClass().getSimpleName();
    }

    @Override
    public int getOrder() {
        return 2;
    }
}
