package net.enset.notificationservice.service;

import net.enset.notificationservice.domain.Notification;
import net.enset.notificationservice.events.CreditEvent;
import net.enset.notificationservice.repository.NotificationRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;

import java.time.Instant;

@Service
public class CreditEventConsumer {
    private static final Logger logger = LoggerFactory.getLogger(CreditEventConsumer.class);
    private final NotificationRepository notifications;
    private final JsonMapper jsonMapper;

    public CreditEventConsumer(NotificationRepository notifications, JsonMapper jsonMapper) {
        this.notifications = notifications;
        this.jsonMapper = jsonMapper;
    }

    @KafkaListener(topics = "${app.kafka.credit-topic}")
    @Transactional
    public void consume(String payload) {
        CreditEvent event = jsonMapper.readValue(payload, CreditEvent.class);
        if (!"DECIDED".equals(event.eventType()) || event.decidedAt() == null) return;
        String eventId = event.eventId().toString();
        if (notifications.existsById(eventId)) {
            logger.info("Ignoring duplicate credit event {}", eventId);
            return;
        }
        String result = "APPROVED".equals(event.status()) ? "acceptée" : "refusée";
        String message = "Votre demande " + event.reference() + " a été " + result + ".";
        if ("REJECTED".equals(event.status()) && event.decisionReason() != null
                && !event.decisionReason().isBlank()) {
            message += " Motif : " + event.decisionReason().trim();
        }
        notifications.save(new Notification(eventId, event.reference(), event.ownerSubject(), event.status(),
                message, Instant.now()));
    }
}
