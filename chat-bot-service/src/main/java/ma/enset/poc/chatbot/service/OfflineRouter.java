package ma.enset.poc.chatbot.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import ma.enset.poc.chatbot.web.ChatResponse;
import org.springframework.stereotype.Component;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Deterministic keyword routing (contract section 9). Still calls the MCP tools, never the LLM.
 */
@Component
public class OfflineRouter {

    public static final String MODE = "OFFLINE";

    static final String UNAVAILABLE =
            "Les services métier (bénéficiaires / virements) sont indisponibles pour le moment. "
                    + "Merci de réessayer dans quelques instants.";

    static final String HELP =
            "Je peux vous renseigner sur les bénéficiaires et les virements, en lecture seule. "
                    + "Exemples : « liste les bénéficiaires », « cherche Ahmed », "
                    + "« liste les virements », « combien de virements en attente ? ».";

    private final BusinessToolGateway gateway;
    private final ObjectMapper mapper;

    public OfflineRouter(BusinessToolGateway gateway, ObjectMapper mapper) {
        this.gateway = gateway;
        this.mapper = mapper;
    }

    public ChatResponse route(String message, String conversationId) {
        String normalized = normalize(message);
        List<String> toolsUsed = new ArrayList<>();

        // "bénéficiaire(s)" normalizes to "beneficiaire(s)" — not "beneficiar".
        if (normalized.contains("benefici")) {
            return answer(conversationId, toolsUsed, "list_beneficiaries", Map.of(), this::describeBeneficiaries);
        }
        if (normalized.contains("virement") || normalized.contains("transfer")) {
            boolean wantsStatistics = normalized.contains("stat")
                    || normalized.contains("how many")
                    || normalized.contains("combien");
            if (wantsStatistics) {
                return answer(conversationId, toolsUsed, "get_transfer_statistics", Map.of(),
                        this::describeStatistics);
            }
            return answer(conversationId, toolsUsed, "list_transfers", Map.of(), this::describeTransfers);
        }
        return new ChatResponse(conversationId, HELP, MODE, toolsUsed);
    }

    private ChatResponse answer(String conversationId, List<String> toolsUsed, String tool,
                                Map<String, Object> arguments, Formatter formatter) {
        ToolResult result = gateway.call(tool, arguments);
        toolsUsed.add(tool);
        String reply = result.success() ? formatter.format(result.text()) : UNAVAILABLE;
        return new ChatResponse(conversationId, reply, MODE, toolsUsed);
    }

    static String normalize(String message) {
        if (message == null) {
            return "";
        }
        String stripped = Normalizer.normalize(message, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "");
        return stripped.toLowerCase();
    }

    private String describeBeneficiaries(String json) {
        JsonNode root = read(json);
        if (root == null || !root.isArray()) {
            return UNAVAILABLE;
        }
        if (root.isEmpty()) {
            return "Aucun bénéficiaire enregistré pour le moment.";
        }
        StringBuilder sb = new StringBuilder(root.size() == 1
                ? "1 bénéficiaire enregistré :"
                : root.size() + " bénéficiaires enregistrés :");
        for (JsonNode node : root) {
            sb.append("\n- ")
                    .append(text(node, "firstName")).append(' ').append(text(node, "lastName"))
                    .append(" — RIB ").append(text(node, "rib"))
                    .append(" (").append(text(node, "personType")).append(')');
        }
        return sb.toString();
    }

    private String describeTransfers(String json) {
        JsonNode root = read(json);
        if (root == null || !root.isArray()) {
            return UNAVAILABLE;
        }
        if (root.isEmpty()) {
            return "Aucun virement enregistré pour le moment.";
        }
        StringBuilder sb = new StringBuilder(root.size() == 1
                ? "1 virement enregistré :"
                : root.size() + " virements enregistrés :");
        for (JsonNode node : root) {
            sb.append("\n- ")
                    .append(text(node, "amount")).append(" DH — ")
                    .append(text(node, "description")).append(" — statut ")
                    .append(text(node, "status"));
        }
        return sb.toString();
    }

    private String describeStatistics(String json) {
        JsonNode root = read(json);
        if (root == null || !root.isObject()) {
            return UNAVAILABLE;
        }
        StringBuilder sb = new StringBuilder("Total : ")
                .append(text(root, "total")).append(" virement(s).")
                .append(" Par statut : ");
        JsonNode byStatus = root.path("byStatus");
        if (byStatus.isObject() && !byStatus.isEmpty()) {
            List<String> parts = new ArrayList<>();
            byStatus.fields().forEachRemaining(entry -> parts.add(entry.getKey() + " = " + entry.getValue().asText()));
            sb.append(String.join(", ", parts));
        } else {
            sb.append("aucun");
        }
        sb.append(". Montant total : ").append(text(root, "totalAmount")).append(" DH.");
        return sb.toString();
    }

    private JsonNode read(String json) {
        try {
            return json == null ? null : mapper.readTree(json);
        } catch (Exception ex) {
            return null;
        }
    }

    private static String text(JsonNode node, String field) {
        JsonNode value = node.path(field);
        return value.isMissingNode() || value.isNull() ? "-" : value.asText();
    }

    @FunctionalInterface
    private interface Formatter {
        String format(String json);
    }
}
