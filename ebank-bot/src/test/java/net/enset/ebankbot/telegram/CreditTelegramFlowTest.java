package net.enset.ebankbot.telegram;

import org.junit.jupiter.api.Test;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.ai.tool.definition.ToolDefinition;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class CreditTelegramFlowTest {
    private final ToolCallbackProvider provider = mock(ToolCallbackProvider.class);
    private final ToolCallback createRequest = callback("credit_createCreditRequestFromTelegram");
    private final ToolCallback listRequests = callback("credit_getTelegramCreditRequests");
    private final CreditTelegramFlow flow = new CreditTelegramFlow(provider);

    CreditTelegramFlowTest() {
        when(provider.getToolCallbacks()).thenReturn(new ToolCallback[]{createRequest, listRequests});
        when(createRequest.call(anyString())).thenReturn("CR-TEST-42");
    }

    @Test
    void creditIsSentToMcpOnlyAfterExplicitConfirmation() {
        assertEquals("Quel montant souhaitez-vous demander en DH ? (minimum 100 DH)", flow.handle(42L, "/credit"));
        flow.handle(42L, "12000");
        String recap = flow.handle(42L, "24");
        assertEquals(true, recap.contains("Répondez CONFIRMER"));
        verify(createRequest, never()).call(anyString());

        assertEquals("CR-TEST-42", flow.handle(42L, "CONFIRMER"));
        verify(createRequest).call("{\"telegramChatId\":\"42\",\"amount\":12000,\"durationMonths\":24}");
    }

    @Test
    void interruptedOrCancelledConversationDoesNotCreateRequest() {
        flow.handle(42L, "/credit");
        flow.handle(42L, "6000");
        flow.handle(42L, "12");

        assertEquals("Demande annulée. Aucune demande n’a été enregistrée.", flow.handle(42L, "/cancel"));
        assertNull(flow.handle(42L, "CONFIRMER"));
        verify(createRequest, never()).call(anyString());
    }

    @Test
    void telegramReplyContainsMcpTextWithoutJsonEnvelope() {
        when(createRequest.call(anyString())).thenReturn("[{\"text\":\"Demande créée : CR-TEST-42\"}]");
        flow.handle(42L, "/credit");
        flow.handle(42L, "12000");
        flow.handle(42L, "24");

        assertEquals("Demande créée : CR-TEST-42", flow.handle(42L, "CONFIRMER"));
    }

    @Test
    void telegramClientCanConsultTheirCreditStatuses() {
        when(listRequests.call(anyString())).thenReturn(
                "[{\"text\":\"CR-TEST-42 - 8000 DH sur 18 mois - Acceptée.\"}]");

        assertEquals("CR-TEST-42 - 8000 DH sur 18 mois - Acceptée.", flow.handle(42L, "/credits"));
        verify(listRequests).call("{\"telegramChatId\":\"42\"}");
    }

    private ToolCallback callback(String name) {
        ToolCallback callback = mock(ToolCallback.class);
        ToolDefinition definition = mock(ToolDefinition.class);
        when(definition.name()).thenReturn(name);
        when(callback.getToolDefinition()).thenReturn(definition);
        return callback;
    }
}
