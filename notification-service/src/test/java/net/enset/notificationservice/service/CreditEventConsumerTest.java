package net.enset.notificationservice.service;

import net.enset.notificationservice.events.CreditEvent;
import net.enset.notificationservice.repository.NotificationRepository;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class CreditEventConsumerTest {
    private final NotificationRepository repository = mock(NotificationRepository.class);
    private final JsonMapper jsonMapper = JsonMapper.shared();
    private final CreditEventConsumer consumer = new CreditEventConsumer(repository, jsonMapper);

    @Test
    void decidedEventCreatesNotificationOnce() {
        UUID eventId = UUID.randomUUID();
        CreditEvent event = new CreditEvent(eventId, "DECIDED", "CR-42", "client-1", "TELEGRAM",
                new BigDecimal("9000"), "REJECTED", Instant.parse("2026-12-01T10:00:00Z"),
                Instant.parse("2026-12-01T11:00:00Z"), "Revenus insuffisants");
        when(repository.existsById(eventId.toString())).thenReturn(false);

        consumer.consume(jsonMapper.writeValueAsString(event));

        verify(repository).save(any());
    }

    @Test
    void duplicateEventDoesNotCreateAnotherNotification() {
        UUID eventId = UUID.randomUUID();
        CreditEvent event = new CreditEvent(eventId, "DECIDED", "CR-42", "client-1", "ANGULAR",
                9000, "APPROVED", Instant.parse("2026-12-01T10:00:00Z"),
                Instant.parse("2026-12-01T11:00:00Z"), null);
        when(repository.existsById(eventId.toString())).thenReturn(true);

        consumer.consume(jsonMapper.writeValueAsString(event));

        verify(repository, never()).save(any());
    }

    @Test
    void creationEventDoesNotNotifyClientBeforeDecision() {
        CreditEvent event = new CreditEvent(UUID.randomUUID(), "CREATED", "CR-42", "client-1", "ANGULAR",
                9000, "PENDING", Instant.parse("2026-12-01T10:00:00Z"), null, null);

        consumer.consume(jsonMapper.writeValueAsString(event));

        verify(repository, never()).save(any());
    }
}
