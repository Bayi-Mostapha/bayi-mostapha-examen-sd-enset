package ma.enset.poc.chatbot.service;

import ma.enset.poc.chatbot.web.ToolInfo;

import java.util.List;
import java.util.Map;

/**
 * Access to the read-only MCP tools exposed by beneficiary-service and transfer-service.
 */
public interface BusinessToolGateway {

    /**
     * Tools currently reachable. Never throws: unreachable servers are simply absent.
     */
    List<ToolInfo> availableTools();

    /**
     * Calls one tool. Never throws: failures are reported through {@link ToolResult#success()}.
     */
    ToolResult call(String tool, Map<String, Object> arguments);
}
