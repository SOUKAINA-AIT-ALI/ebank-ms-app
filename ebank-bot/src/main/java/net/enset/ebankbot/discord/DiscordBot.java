package net.enset.ebankbot.discord;

import com.zgamelogic.discord.annotations.DiscordController;
import com.zgamelogic.discord.annotations.DiscordMapping;
import net.dv8tion.jda.api.events.message.MessageReceivedEvent;
import net.enset.ebankbot.agents.EbankAIAgent;

@DiscordController
public class DiscordBot {

    private final EbankAIAgent ebankAIAgent;

    public DiscordBot(EbankAIAgent ebankAIAgent) {
        this.ebankAIAgent = ebankAIAgent;
    }

    @DiscordMapping
    public void perform(MessageReceivedEvent event) {
        // 1. Ignorer les messages envoyés par d'autres bots (pour éviter les boucles infinies)
        if (event.getAuthor().isBot()) return;

        // 2. Récupérer le contenu textuel du message
        String query = event.getMessage().getContentRaw();

        // 3. Appel à l'agent IA
        // (Adapté à ta méthode : on passe le query et un conversationId unique basé sur l'ID de l'utilisateur Discord)
        String response = ebankAIAgent.chat(query, "discord-" + event.getAuthor().getId());

        // 4. Envoyer la réponse de l'IA dans le canal Discord
        event.getChannel().sendMessage(response).queue();
    }
}