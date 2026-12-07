package ma.enset.poc.chatbot.web;

import java.util.List;

public record ChatResponse(String conversationId, String reply, String mode, List<String> toolsUsed) {
}
