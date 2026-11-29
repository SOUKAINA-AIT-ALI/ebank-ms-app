package net.enset.ebankbot.telegram;

import jakarta.annotation.PostConstruct;
import net.enset.ebankbot.agents.EbankAIAgent;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.content.Media;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.UrlResource;
import org.springframework.stereotype.Component;
import org.springframework.util.MimeTypeUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.telegram.telegrambots.bots.TelegramLongPollingBot;
import org.telegram.telegrambots.meta.TelegramBotsApi;
import org.telegram.telegrambots.meta.api.methods.ActionType;
import org.telegram.telegrambots.meta.api.methods.GetFile;
import org.telegram.telegrambots.meta.api.methods.send.SendChatAction;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.objects.File;
import org.telegram.telegrambots.meta.api.objects.PhotoSize;
import org.telegram.telegrambots.meta.api.objects.Update;
import org.telegram.telegrambots.meta.exceptions.TelegramApiException;
import org.telegram.telegrambots.updatesreceivers.DefaultBotSession;

import java.net.URL;
import java.util.ArrayList;
import java.util.List;

@Component
public class TelegramBot extends TelegramLongPollingBot {
    private static final Logger logger = LoggerFactory.getLogger(TelegramBot.class);

    @Value("${telegram.token}")
    private String telegramBotToken;

    private final EbankAIAgent aiAgent;

    public TelegramBot(EbankAIAgent aiAgent) {
        this.aiAgent = aiAgent;
    }

    @PostConstruct
    public void registerTelegramBot() {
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
                sendTextMessage(chatId, "Bonjour ! Posez-moi une question sur les clients ou les comptes bancaires.");
                return;
            }

            List<PhotoSize> photos = update.getMessage().getPhoto();
            List<Media> mediaList = new ArrayList<>();
            String caption = null;

            // Gestion des images (pour Spring AI Vision)
            if (photos != null && !photos.isEmpty()) {
                caption = update.getMessage().getCaption();
                if (caption == null) caption = "Que voyez-vous dans cette image ?";

                PhotoSize largestPhoto = photos.get(photos.size() - 1);
                GetFile getFile = new GetFile();
                getFile.setFileId(largestPhoto.getFileId());
                File file = execute(getFile);
                String fileUrl = "https://api.telegram.org/file/bot" + getBotToken() + "/" + file.getFilePath();

                mediaList.add(Media.builder()
                        .id(largestPhoto.getFileId())
                        .mimeType(MimeTypeUtils.IMAGE_PNG)
                        .data(new UrlResource(new URL(fileUrl)))
                        .build());
            }

            String query = (messageText != null) ? messageText : caption;
            UserMessage userMessage = UserMessage.builder().text(query).media(mediaList).build();

            sendTypingAction(chatId);
            logger.info("Appel Gemini/MCP démarré (chat {})", chatId);
            String answer = aiAgent.chat(new Prompt(userMessage), "telegram-" + chatId);
            logger.info("Appel Gemini/MCP terminé (chat {}, réponse vide: {})", chatId,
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
                    sendTextMessage(chatId, "Une erreur empêche le traitement de votre message. Consultez les logs du bot pour le détail.");
                } catch (TelegramApiException sendError) {
                    logger.error("Impossible d’envoyer le message d’erreur Telegram (chat {})", chatId, sendError);
                }
            }
        }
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
