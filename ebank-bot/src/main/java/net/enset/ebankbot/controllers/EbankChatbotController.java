package net.enset.ebankbot.controllers;

import net.enset.ebankbot.agents.EbankAIAgent;

import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;

@RestController
public class EbankChatbotController {
    private final EbankAIAgent ebankAIAgent;

    public EbankChatbotController(EbankAIAgent ebankAIAgent) {
        this.ebankAIAgent = ebankAIAgent;
    }


    @GetMapping("/chat")
    public String chat(
            @RequestParam(name = "query", defaultValue = "Bonjour") String query,
            @RequestParam(name = "conversationId", defaultValue = "default") String conversationId) {
        // Envoie la requête au LLM et renvoie sa réponse texte.
        return ebankAIAgent.chat(query, conversationId);
    }
    @GetMapping(value = "/chatStream" , produces = MediaType.TEXT_PLAIN_VALUE)
    public Flux<String> chatStream(
            @RequestParam(name = "query", defaultValue = "Hello") String query,
            @RequestParam(name = "conversationId", defaultValue = "default") String conversationId) {
        return ebankAIAgent.chatStream(query, conversationId);
    }
}
