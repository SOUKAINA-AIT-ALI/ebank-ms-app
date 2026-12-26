package net.enset.ebankbot.telegram;

import jakarta.annotation.PostConstruct;
import net.enset.ebankbot.agents.EbankAIAgent;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.telegram.telegrambots.bots.TelegramLongPollingBot;
import org.telegram.telegrambots.meta.TelegramBotsApi;
import org.telegram.telegrambots.meta.api.methods.ActionType;
import org.telegram.telegrambots.meta.api.methods.send.SendChatAction;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.objects.Update;
import org.telegram.telegrambots.meta.exceptions.TelegramApiException;
import org.telegram.telegrambots.updatesreceivers.DefaultBotSession;


@Component
public class TelegramBot extends TelegramLongPollingBot {
    private static final Logger logger = LoggerFactory.getLogger(TelegramBot.class);

    @Value("${telegram.token}")
    private String telegramBotToken;

    private final EbankAIAgent aiAgent;
    private final CreditTelegramFlow creditFlow;

    public TelegramBot(EbankAIAgent aiAgent, CreditTelegramFlow creditFlow) {
        this.aiAgent = aiAgent;
        this.creditFlow = creditFlow;
    }

    @PostConstruct
    public void registerTelegramBot() {
        if (telegramBotToken == null || telegramBotToken.isBlank()) {
            logger.warn("TELEGRAM_TOKEN n’est pas défini : le bot Telegram ne sera pas enregistré. L’API web reste disponible.");
            return;
        }

        try {
            TelegramBotsApi api = new TelegramBotsApi(DefaultBotSession.class);
            api.registerBot(this);
            logger.info("Bot Telegram enregistré et en attente de messages");
        } catch (TelegramApiException e) {
            throw new RuntimeException("Erreur d'enregistrement du bot Telegram", e);
        }
    }

    @Override
    public void onUpdateReceived(Update update) {
        Long chatId = null;
        try {
            if (!update.hasMessage()) return;

            chatId = update.getMessage().getChatId();
            String messageText = update.getMessage().getText();
            logger.info("Message Telegram reçu (chat {})", chatId);

            if (messageText != null && (messageText.equals("/start") || messageText.equals("/help"))) {
                sendTextMessage(chatId, "Bonjour ! Posez une question sur les comptes, utilisez /link CODE pour lier votre compte, /credit pour une demande de crédit et /credits pour consulter vos demandes.");
                return;
            }

            String creditReply = creditFlow.handle(chatId, messageText);
            if (creditReply != null) {
                sendTextMessage(chatId, creditReply);
                return;
            }

            // Le modèle Groq configuré ici accepte les messages texte, pas les images.
            if (update.getMessage().hasPhoto()) {
                sendTextMessage(chatId, "Je ne peux pas analyser les images pour le moment. Envoyez votre question sous forme de texte.");
                return;
            }

            if (messageText == null || messageText.isBlank()) {
                sendTextMessage(chatId, "Envoyez votre question sous forme de texte.");
                return;
            }

            UserMessage userMessage = UserMessage.builder().text(messageText).build();

            sendTypingAction(chatId);
            logger.info("Appel Groq/MCP démarré (chat {})", chatId);
            String answer = aiAgent.chat(new Prompt(userMessage), "telegram-" + chatId);
            logger.info("Appel Groq/MCP terminé (chat {}, réponse vide: {})", chatId,
                    answer == null || answer.isBlank());
            if (answer == null || answer.isBlank()) {
                logger.warn("Le modèle a renvoyé une réponse vide pour le chat Telegram {}", chatId);
                sendTextMessage(chatId, "Je n’ai pas reçu de réponse du service IA. Réessayez dans un instant.");
            } else {
                sendTextMessage(chatId, answer);
            }

        } catch (Exception e) {
            logger.error("Erreur lors du traitement du message Telegram (chat {})", chatId, e);
            if (chatId != null) {
                try {
                    String errorMessage = isProviderLimitExceeded(e)
                            ? "La limite d’utilisation du service IA est atteinte. Réessayez plus tard."
                            : "Une erreur empêche le traitement de votre message. Consultez les logs du bot pour le détail.";
                    sendTextMessage(chatId, errorMessage);
                } catch (TelegramApiException sendError) {
                    logger.error("Impossible d’envoyer le message d’erreur Telegram (chat {})", chatId, sendError);
                }
            }
        }
    }

    private boolean isProviderLimitExceeded(Throwable error) {
        for (Throwable cause = error; cause != null; cause = cause.getCause()) {
            String message = cause.getMessage();
            if (message != null && (message.contains("429")
                    || message.toLowerCase().contains("resource_exhausted")
                    || message.toLowerCase().contains("quota exceeded")
                    || message.toLowerCase().contains("rate limit"))) {
                return true;
            }
        }
        return false;
    }

    @Override
    public String getBotUsername() {
        return "ENSETAIBot"; // Mets le nom de ton bot Telegram ici
    }

    @Override
    public String getBotToken() {
        return telegramBotToken;
    }

    private void sendTextMessage(long chatId, String text) throws TelegramApiException {
        SendMessage sendMessage = new SendMessage(String.valueOf(chatId), text);
        execute(sendMessage);
    }

    private void sendTypingAction(long chatId) throws TelegramApiException {
        SendChatAction sendChatAction = new SendChatAction();
        sendChatAction.setChatId(String.valueOf(chatId));
        sendChatAction.setAction(ActionType.TYPING);
        execute(sendChatAction);
    }
}
