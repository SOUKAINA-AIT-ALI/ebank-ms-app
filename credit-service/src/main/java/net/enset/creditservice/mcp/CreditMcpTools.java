package net.enset.creditservice.mcp;

import net.enset.creditservice.api.CreditRequestInput;
import net.enset.creditservice.api.CreditRequestView;
import net.enset.creditservice.service.CreditRequestService;
import net.enset.creditservice.service.TelegramLinkService;
import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpToolParam;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;
import java.util.stream.Collectors;

@Component
public class CreditMcpTools {
    private final TelegramLinkService telegramLinks;
    private final CreditRequestService creditRequests;

    public CreditMcpTools(TelegramLinkService telegramLinks, CreditRequestService creditRequests) {
        this.telegramLinks = telegramLinks;
        this.creditRequests = creditRequests;
    }

    @McpTool(description = "Associe un compte Telegram à un compte E-Bank avec un code à usage unique généré depuis une session Angular authentifiée.")
    public String linkTelegramAccount(
            @McpToolParam(description = "Code temporaire affiché dans l’espace Angular du client") String code,
            @McpToolParam(description = "Identifiant de conversation Telegram fourni par le serveur Telegram") String telegramChatId) {
        telegramLinks.link(code, telegramChatId);
        return "Compte Telegram associé. Tu peux maintenant déposer une demande de crédit.";
    }

    @McpTool(description = "Enregistre une demande de crédit Telegram déjà récapitulée et explicitement confirmée par le client.")
    public CreditRequestView createCreditRequestFromTelegram(
            @McpToolParam(description = "Identifiant de conversation Telegram authentifié par le bot") String telegramChatId,
            @McpToolParam(description = "Montant demandé, en dirhams") BigDecimal amount,
            @McpToolParam(description = "Durée demandée, en mois") int durationMonths) {
        return creditRequests.submitTelegram(telegramChatId,
                new CreditRequestInput(amount, durationMonths));
    }

    @McpTool(description = "Lists the linked Telegram client's credit requests and their current statuses.")
    public String getTelegramCreditRequests(
            @McpToolParam(description = "Telegram conversation ID authenticated by the bot") String telegramChatId) {
        List<CreditRequestView> requests = creditRequests.findTelegramMine(telegramChatId);
        if (requests.isEmpty()) return "Aucune demande de cr\u00e9dit n'est associ\u00e9e \u00e0 ce compte.";
        return requests.stream().map(request -> {
            String status = switch (request.status()) {
                case PENDING -> "En attente";
                case APPROVED -> "Accept\u00e9e";
                case REJECTED -> "Refus\u00e9e";
            };
            String reason = request.decisionReason() == null || request.decisionReason().isBlank()
                    ? "" : " Motif : " + request.decisionReason();
            return request.reference() + " — " + request.amount().stripTrailingZeros().toPlainString()
                    + " DH sur " + request.durationMonths() + " mois — " + status + "." + reason;
        }).collect(Collectors.joining("\n"));
    }
}
