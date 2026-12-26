package net.enset.ebankbot.agents;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;


@Service
public class EbankAIAgent {
    private final ChatClient chatClient;

    public EbankAIAgent(ChatClient.Builder chatClient,
                        ChatMemory chatMemory,
                        ToolCallbackProvider tools) {
        this.chatClient = chatClient
                .defaultSystem("""
                Vous êtes un assistant bancaire intelligent.
                Répondez aux questions de l'utilisateur à propos des clients et des comptes bancaires.
                Utilisez les outils mis à votre disposition pour obtenir les informations réelles.
                
                IMPORTANT : Quand vous présentez les détails d'un compte ou d'un client, 
                utilisez TOUJOURS une liste à puces avec les clés en gras, comme ceci :
                - **ID** : valeur
                - **Type** : valeur
                - **Solde** : valeur
                - **Date de création** : valeur
                - **ID du client** : valeur
                
                Ne jamais utiliser de tableau Markdown pour présenter un seul élément.
                Les tableaux sont réservés uniquement aux listes de plusieurs éléments.
                
                Si vous n'avez pas assez d'informations, répondez : JE NE SAIS PAS.
                """) // ← NOUVEAU : le prompt système
                .defaultAdvisors(MessageChatMemoryAdvisor.builder(chatMemory).build())
                .defaultTools(java.util.Arrays.stream(tools.getToolCallbacks())
                        .filter(tool -> !tool.getToolDefinition().name().toLowerCase().contains("credit"))
                        .toArray(ToolCallback[]::new))
                .build();
    }

    public String chat(String query, String conversationId) {
        // Envoie la requête au LLM et renvoie sa réponse texte.
        return chatClient.prompt(query)
                .advisors(advisor -> advisor.param(ChatMemory.CONVERSATION_ID, conversationId))
                .call()
                .content();
    }

    public String chat(Prompt prompt, String conversationId) {
        return chatClient.prompt(prompt)
                .advisors(advisor -> advisor.param(ChatMemory.CONVERSATION_ID, conversationId))
                .call()
                .content();
    }
    public Flux<String> chatStream(String query, String conversationId) {
        return chatClient.prompt(query)
                .advisors(advisor -> advisor.param(ChatMemory.CONVERSATION_ID, conversationId))
                .stream()
                .content();
    }

}
