package ma.enset.poc.beneficiary.mcp;

import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.ai.tool.method.MethodToolCallbackProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Exposes the {@code @Tool} methods of {@link BeneficiaryMcpTools} to the
 * Spring AI MCP server, so MCP clients (the chat-bot) can discover them.
 */
@Configuration
public class McpToolsConfig {

    @Bean
    public ToolCallbackProvider beneficiaryToolCallbacks(BeneficiaryMcpTools tools) {
        return MethodToolCallbackProvider.builder().toolObjects(tools).build();
    }
}
