package ma.enset.poc.chatbot.service;

/**
 * Result of one MCP tool invocation. {@code text} holds the raw JSON payload returned by the tool.
 */
public record ToolResult(boolean success, String tool, String text, String failureReason) {

    public static ToolResult ok(String tool, String text) {
        return new ToolResult(true, tool, text, null);
    }

    public static ToolResult failed(String tool, String reason) {
        return new ToolResult(false, tool, null, reason);
    }
}
