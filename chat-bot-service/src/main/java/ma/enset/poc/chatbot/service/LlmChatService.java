package ma.enset.poc.chatbot.service;

import io.modelcontextprotocol.client.McpSyncClient;
import ma.enset.poc.chatbot.web.ChatResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.mcp.SyncMcpToolCallbackProvider;
import org.springframework.ai.openai.OpenAiChatModel;
import org.springframework.ai.openai.OpenAiChatOptions;
import org.springframework.ai.openai.api.OpenAiApi;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.definition.ToolDefinition;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * LLM mode: Spring AI ChatClient against an OpenAI-compatible endpoint, with the MCP tools attached
 * and a small in-memory history per conversationId.
 */
@Component
public class LlmChatService {

    private static final Logger log = LoggerFactory.getLogger(LlmChatService.class);

    private static final int MAX_HISTORY_MESSAGES = 20;

    private static final String SYSTEM_PROMPT = """
            Tu es un assistant bancaire en LECTURE SEULE pour une application de gestion de bénéficiaires et de virements.
            Utilise uniquement les données renvoyées par les outils MCP. N'invente jamais de données, de montants,
            de RIB ni d'identifiants. Si un outil ne renvoie rien, dis-le clairement.
            Réponds en français, de façon concise et factuelle.
            """;

    private final McpServerRegistry registry;
    private final String apiKey;
    private final ChatModel chatModel;
    private final Map<String, List<Message>> histories = new ConcurrentHashMap<>();

    public LlmChatService(McpServerRegistry registry,
                          @Value("${bank.chatbot.llm.api-key:}") String apiKey,
                          @Value("${bank.chatbot.llm.base-url:https://api.groq.com/openai}") String baseUrl,
                          @Value("${bank.chatbot.llm.completions-path:/v1/chat/completions}") String completionsPath,
                          @Value("${bank.chatbot.llm.model:llama-3.3-70b-versatile}") String model) {
        this.registry = registry;
        this.apiKey = apiKey;
        this.chatModel = isEnabled(apiKey) ? buildModel(apiKey, baseUrl, completionsPath, model) : null;
    }

    private static boolean isEnabled(String key) {
        return key != null && !key.isBlank();
    }

    private static ChatModel buildModel(String apiKey, String baseUrl, String completionsPath, String model) {
        OpenAiApi api = OpenAiApi.builder()
                .baseUrl(baseUrl)
                .apiKey(apiKey)
                .completionsPath(completionsPath)
                .build();
        return OpenAiChatModel.builder()
                .openAiApi(api)
                .defaultOptions(OpenAiChatOptions.builder().model(model).temperature(0.2).build())
                .build();
    }

    public boolean enabled() {
        return chatModel != null;
    }

    public ChatResponse chat(String message, String conversationId) {
        if (!enabled()) {
            return new ChatResponse(conversationId, OfflineRouter.HELP, "LLM", List.of());
        }

        List<McpSyncClient> clients = registry.connectedClients();
        if (clients.isEmpty()) {
            return new ChatResponse(conversationId, OfflineRouter.UNAVAILABLE, "LLM", List.of());
        }

        Set<String> used = new LinkedHashSet<>();
        ToolCallback[] callbacks = recording(new SyncMcpToolCallbackProvider(clients).getToolCallbacks(), used);

        List<Message> history = histories.computeIfAbsent(conversationId,
                key -> Collections.synchronizedList(new ArrayList<>()));
        List<Message> messages;
        synchronized (history) {
            messages = new ArrayList<>(history);
        }
        messages.add(new UserMessage(message));

        try {
            String reply = ChatClient.builder(chatModel).build()
                    .prompt()
                    .system(SYSTEM_PROMPT)
                    .messages(messages.toArray(new Message[0]))
                    .toolCallbacks(callbacks)
                    .call()
                    .content();

            if (reply == null || reply.isBlank()) {
                reply = "Je n'ai pas de réponse à vous donner pour cette question.";
            }
            remember(history, message, reply);
            return new ChatResponse(conversationId, reply, "LLM", List.copyOf(used));
        } catch (Exception ex) {
            log.warn("LLM call failed: {}", ex.toString());
            return new ChatResponse(conversationId,
                    "Le modèle de langage est momentanément indisponible. Réessayez dans quelques instants.",
                    "LLM", List.copyOf(used));
        }
    }

    private void remember(List<Message> history, String message, String reply) {
        synchronized (history) {
            history.add(new UserMessage(message));
            history.add(new AssistantMessage(reply));
            while (history.size() > MAX_HISTORY_MESSAGES) {
                history.remove(0);
            }
        }
    }

    private static ToolCallback[] recording(ToolCallback[] delegates, Set<String> used) {
        ToolCallback[] wrapped = new ToolCallback[delegates.length];
        for (int i = 0; i < delegates.length; i++) {
            wrapped[i] = new RecordingToolCallback(delegates[i], used);
        }
        return wrapped;
    }

    /** Records which tools the model actually invoked, for the {@code toolsUsed} field. */
    private record RecordingToolCallback(ToolCallback delegate, Set<String> used) implements ToolCallback {

        @Override
        public ToolDefinition getToolDefinition() {
            return delegate.getToolDefinition();
        }

        @Override
        public String call(String toolInput) {
            used.add(delegate.getToolDefinition().name());
            return delegate.call(toolInput);
        }
    }
}
