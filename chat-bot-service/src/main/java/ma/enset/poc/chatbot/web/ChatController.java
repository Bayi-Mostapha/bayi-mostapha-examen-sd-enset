package ma.enset.poc.chatbot.web;

import ma.enset.poc.chatbot.service.BusinessToolGateway;
import ma.enset.poc.chatbot.service.ChatService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/chat")
public class ChatController {

    private final ChatService chatService;
    private final BusinessToolGateway toolGateway;

    public ChatController(ChatService chatService, BusinessToolGateway toolGateway) {
        this.chatService = chatService;
        this.toolGateway = toolGateway;
    }

    @PostMapping
    public ChatResponse chat(@RequestBody(required = false) ChatRequest request) {
        return chatService.chat(request);
    }

    @GetMapping("/tools")
    public List<ToolInfo> tools() {
        return toolGateway.availableTools();
    }
}
