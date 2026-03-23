package com.shopsavvy.shopshavvy.service;

import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;

import java.util.List;

@Service
@RequiredArgsConstructor
public class OllamaChatService {

    private final WebClient ollamaWebClient;

    public String chat(String model, String userMessage) {
        ChatRequest request = new ChatRequest();
        request.setModel(model);
        request.setStream(false);
        request.setMessages(List.of(new Message("user", userMessage)));

        ChatResponse response = ollamaWebClient.post()
                .uri("/api/chat")
                .bodyValue(request)
                .retrieve()
                .bodyToMono(ChatResponse.class)
                .block();

        if (response == null ||
                response.getMessage() == null ||
                response.getMessage().getContent() == null) {
            return "";
        }

        return response.getMessage().getContent();
    }

    @Data
    public static class ChatRequest {
        private String model;
        private Boolean stream;
        private List<Message> messages;
    }

    @Data
    public static class Message {
        private String role;
        private String content;

        public Message(String role, String content) {
            this.role = role;
            this.content = content;
        }
    }

    @Data
    public static class ChatResponse {
        private boolean done;
        private Message message;
    }
}
