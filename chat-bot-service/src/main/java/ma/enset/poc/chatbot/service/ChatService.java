package ma.enset.poc.chatbot.service;

import ma.enset.poc.chatbot.web.ChatRequest;
import ma.enset.poc.chatbot.web.ChatResponse;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
public class ChatService {

    private final OfflineRouter offlineRouter;
    private final LlmChatService llmChatService;

    public ChatService(OfflineRouter offlineRouter, LlmChatService llmChatService) {
        this.offlineRouter = offlineRouter;
        this.llmChatService = llmChatService;
    }

    public ChatResponse chat(ChatRequest request) {
        String message = request == null ? null : request.message();
        if (message == null || message.isBlank()) {
            throw new IllegalArgumentException("Message must not be blank");
        }
        String conversationId = request.conversationId();
        if (conversationId == null || conversationId.isBlank()) {
            conversationId = UUID.randomUUID().toString();
        }
        String trimmed = message.trim();
        if (!llmChatService.enabled()) {
            return offlineRouter.route(trimmed, conversationId);
        }
        try {
            return llmChatService.chat(trimmed, conversationId);
        } catch (Exception ex) {
            // The configured LLM provider is unreachable or rejected the call:
            // keep the assistant usable by answering from the MCP tools (OFFLINE mode).
            return offlineRouter.route(trimmed, conversationId);
        }
    }
}
