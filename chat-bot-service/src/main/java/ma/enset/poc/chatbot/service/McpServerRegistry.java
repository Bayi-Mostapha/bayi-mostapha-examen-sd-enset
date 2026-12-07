package ma.enset.poc.chatbot.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.modelcontextprotocol.client.McpClient;
import io.modelcontextprotocol.client.McpSyncClient;
import io.modelcontextprotocol.client.transport.HttpClientSseClientTransport;
import io.modelcontextprotocol.spec.McpSchema;
import ma.enset.poc.chatbot.web.ToolInfo;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.net.http.HttpClient;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Holds the SSE MCP clients of the business services.
 * <p>
 * Clients are created on first use (never during startup, so the service reports health UP while the
 * business services are down) and re-created on the next request after a failure, honouring a small
 * retry delay so an unavailable server is not hammered.
 */
@Component
public class McpServerRegistry implements BusinessToolGateway, AutoCloseable {

    private static final Logger log = LoggerFactory.getLogger(McpServerRegistry.class);

    private record ServerSpec(String name, String url) {
    }

    private final List<ServerSpec> servers;
    private final ObjectMapper mapper;
    private final Duration connectTimeout;
    private final long retryDelayMs;

    private final Map<String, McpSyncClient> clients = new ConcurrentHashMap<>();
    private final Map<String, List<McpSchema.Tool>> tools = new ConcurrentHashMap<>();
    private final Map<String, Long> lastFailureAt = new ConcurrentHashMap<>();

    public McpServerRegistry(ObjectMapper mapper,
                             @Value("${bank.chatbot.beneficiary-mcp-url:http://beneficiary-service:8081}") String beneficiaryUrl,
                             @Value("${bank.chatbot.transfer-mcp-url:http://transfer-service:8082}") String transferUrl,
                             @Value("${bank.chatbot.connect-timeout-ms:2500}") long connectTimeoutMs,
                             @Value("${bank.chatbot.retry-delay-ms:5000}") long retryDelayMs) {
        this.mapper = mapper;
        this.connectTimeout = Duration.ofMillis(connectTimeoutMs);
        this.retryDelayMs = retryDelayMs;
        this.servers = List.of(new ServerSpec("beneficiary-mcp", beneficiaryUrl),
                new ServerSpec("transfer-mcp", transferUrl));
    }

    private McpSyncClient clientFor(ServerSpec spec) {
        McpSyncClient existing = clients.get(spec.name());
        if (existing != null) {
            return existing;
        }
        synchronized (this) {
            existing = clients.get(spec.name());
            if (existing != null) {
                return existing;
            }
            Long lastFailure = lastFailureAt.get(spec.name());
            if (lastFailure != null && System.currentTimeMillis() - lastFailure < retryDelayMs) {
                return null;
            }
            try {
                HttpClient.Builder http = HttpClient.newBuilder().connectTimeout(connectTimeout);
                McpSyncClient client = McpClient
                        .sync(new HttpClientSseClientTransport(http, spec.url(), mapper))
                        .requestTimeout(Duration.ofSeconds(30))
                        .initializationTimeout(connectTimeout)
                        .build();
                client.initialize();
                clients.put(spec.name(), client);
                lastFailureAt.remove(spec.name());
                log.info("MCP server '{}' connected at {}", spec.name(), spec.url());
                return client;
            } catch (Exception ex) {
                lastFailureAt.put(spec.name(), System.currentTimeMillis());
                log.warn("MCP server '{}' unreachable at {} ({})", spec.name(), spec.url(), ex.toString());
                return null;
            }
        }
    }

    private List<McpSchema.Tool> toolsFor(ServerSpec spec, McpSyncClient client) {
        List<McpSchema.Tool> cached = tools.get(spec.name());
        if (cached != null) {
            return cached;
        }
        try {
            List<McpSchema.Tool> discovered = client.listTools().tools();
            tools.put(spec.name(), discovered);
            return discovered;
        } catch (Exception ex) {
            log.warn("Could not list tools of '{}': {}", spec.name(), ex.toString());
            drop(spec.name());
            return List.of();
        }
    }

    private void drop(String serverName) {
        tools.remove(serverName);
        McpSyncClient client = clients.remove(serverName);
        lastFailureAt.put(serverName, System.currentTimeMillis());
        if (client != null) {
            try {
                client.close();
            } catch (Exception ignored) {
                // best effort
            }
        }
    }

    public List<McpSyncClient> connectedClients() {
        List<McpSyncClient> connected = new ArrayList<>();
        for (ServerSpec spec : servers) {
            McpSyncClient client = clientFor(spec);
            if (client != null) {
                connected.add(client);
            }
        }
        return connected;
    }

    @Override
    public List<ToolInfo> availableTools() {
        List<ToolInfo> result = new ArrayList<>();
        Set<String> seen = new LinkedHashSet<>();
        for (ServerSpec spec : servers) {
            McpSyncClient client = clientFor(spec);
            if (client == null) {
                continue;
            }
            for (McpSchema.Tool tool : toolsFor(spec, client)) {
                if (seen.add(tool.name())) {
                    result.add(new ToolInfo(tool.name(), tool.description()));
                }
            }
        }
        return result;
    }

    @Override
    public ToolResult call(String tool, Map<String, Object> arguments) {
        Map<String, Object> safeArguments = arguments == null ? Map.of() : arguments;
        for (ServerSpec spec : servers) {
            McpSyncClient client = clientFor(spec);
            if (client == null) {
                continue;
            }
            boolean servedHere = toolsFor(spec, client).stream().anyMatch(t -> t.name().equals(tool));
            if (!servedHere) {
                continue;
            }
            try {
                McpSchema.CallToolResult result = client.callTool(new McpSchema.CallToolRequest(tool, safeArguments));
                if (Boolean.TRUE.equals(result.isError())) {
                    return ToolResult.failed(tool, "tool returned an error");
                }
                return ToolResult.ok(tool, textOf(result));
            } catch (Exception ex) {
                log.warn("MCP call '{}' failed: {}", tool, ex.toString());
                drop(spec.name());
                return ToolResult.failed(tool, ex.toString());
            }
        }
        return ToolResult.failed(tool, "no reachable MCP server exposes '" + tool + "'");
    }

    private String textOf(McpSchema.CallToolResult result) {
        if (result.content() == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        for (McpSchema.Content content : result.content()) {
            if (content instanceof McpSchema.TextContent textContent) {
                sb.append(textContent.text());
            }
        }
        return sb.toString();
    }

    @Override
    public void close() {
        for (String name : List.copyOf(clients.keySet())) {
            drop(name);
        }
    }
}
