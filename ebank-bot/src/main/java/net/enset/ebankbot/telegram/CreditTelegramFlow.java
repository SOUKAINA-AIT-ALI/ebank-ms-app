package net.enset.ebankbot.telegram;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class CreditTelegramFlow {
    private final ToolCallbackProvider tools;
    private final ObjectMapper objectMapper = new ObjectMapper();
    private final Map<Long, Conversation> conversations = new ConcurrentHashMap<>();

    public CreditTelegramFlow(ToolCallbackProvider tools) {
        this.tools = tools;
    }

    public String handle(long chatId, String message) {
        String text = message == null ? "" : message.trim();
        String lower = text.toLowerCase();

        if (lower.startsWith("/link ")) {
            String code = text.substring(6).trim();
            if (!code.matches("\\d{6}")) return "Le code doit contenir 6 chiffres. Récupérez-le dans votre espace E-Bank.";
            return call("linkTelegramAccount", "{\"code\":\"" + code + "\",\"telegramChatId\":\"" + chatId + "\"}");
        }
        if (lower.equals("/credits") || lower.equals("/mescredits")) {
            return call("getTelegramCreditRequests", "{\"telegramChatId\":\"" + chatId + "\"}");
        }
        if (lower.equals("/credit")) {
            conversations.put(chatId, new Conversation());
            return "Quel montant souhaitez-vous demander en DH ? (minimum 100 DH)";
        }
        if (lower.equals("/cancel") || lower.equals("annuler")) {
            if (conversations.remove(chatId) != null) return "Demande annulée. Aucune demande n’a été enregistrée.";
            return "Aucune demande de crédit n’est en cours.";
        }

        Conversation conversation = conversations.get(chatId);
        if (conversation == null) return null;
        if (conversation.amount == null) {
            try {
                BigDecimal amount = new BigDecimal(text.replace(',', '.'));
                if (amount.compareTo(new BigDecimal("100")) < 0) return "Le montant minimum est 100 DH. Entrez le montant souhaité.";
                conversation.amount = amount;
                return "Sur combien de mois ? Entrez un nombre entre 1 et 360.";
            } catch (NumberFormatException error) {
                return "Entrez un montant valide, par exemple 25000.";
            }
        }
        if (conversation.durationMonths == null) {
            try {
                int months = Integer.parseInt(text);
                if (months < 1 || months > 360) return "La durée doit être comprise entre 1 et 360 mois.";
                conversation.durationMonths = months;
                return "Récapitulatif : " + conversation.amount.toPlainString() + " DH sur " + months
                        + " mois. Répondez CONFIRMER pour enregistrer, ou ANNULER.";
            } catch (NumberFormatException error) {
                return "Entrez une durée en mois, par exemple 24.";
            }
        }
        if (lower.equals("confirmer") || lower.equals("confirme") || lower.equals("confirm") || lower.equals("oui")) {
            String json = "{\"telegramChatId\":\"" + chatId + "\",\"amount\":"
                    + conversation.amount.toPlainString() + ",\"durationMonths\":" + conversation.durationMonths + "}";
            conversations.remove(chatId);
            return call("createCreditRequestFromTelegram", json);
        }
        return "Pour enregistrer cette demande, répondez CONFIRMER. Pour l’abandonner, répondez ANNULER.";
    }

    private String call(String toolName, String input) {
        ToolCallback callback = Arrays.stream(tools.getToolCallbacks())
                .filter(tool -> tool.getToolDefinition().name().endsWith(toolName))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("Outil MCP indisponible : " + toolName));
        return plainText(callback.call(input));
    }

    private String plainText(String result) {
        try {
            JsonNode root = objectMapper.readTree(result);
            if (root.isArray()) {
                StringBuilder text = new StringBuilder();
                for (JsonNode item : root) {
                    JsonNode content = item.get("text");
                    if (content != null && content.isTextual()) {
                        if (!text.isEmpty()) text.append('\n');
                        text.append(content.asText());
                    }
                }
                if (!text.isEmpty()) return text.toString();
            } else if (root.isObject() && root.path("text").isTextual()) {
                return root.path("text").asText();
            }
        } catch (Exception ignored) {
            // MCP callbacks can also return an ordinary text response.
        }
        return result;
    }

    private static final class Conversation {
        private BigDecimal amount;
        private Integer durationMonths;
    }
}
