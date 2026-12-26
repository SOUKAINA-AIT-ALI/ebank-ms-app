package net.enset.creditservice.service;

import net.enset.creditservice.api.CreditRequestInput;
import net.enset.creditservice.domain.CreditChannel;
import net.enset.creditservice.domain.CreditRequest;
import net.enset.creditservice.domain.CreditRequestStatus;
import net.enset.creditservice.domain.TelegramAccountLink;
import net.enset.creditservice.events.CreditDomainEvent;
import net.enset.creditservice.repository.CreditRequestRepository;
import net.enset.creditservice.repository.TelegramAccountLinkRepository;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.when;

class CreditRequestServiceTest {
    private final CreditRequestRepository requests = mock(CreditRequestRepository.class);
    private final TelegramAccountLinkRepository telegramLinks = mock(TelegramAccountLinkRepository.class);
    private final ApplicationEventPublisher eventPublisher = mock(ApplicationEventPublisher.class);
    private final Clock clock = Clock.fixed(Instant.parse("2026-12-01T10:00:00Z"), ZoneOffset.UTC);
    private final CreditRequestService service = new CreditRequestService(requests, telegramLinks, eventPublisher, clock);

    @Test
    void clientRequestIsSavedAsPendingWithAuthenticatedOwner() {
        when(requests.save(any(CreditRequest.class))).thenAnswer(invocation -> invocation.getArgument(0));

        var saved = service.submitAngular("client-subject-1", "client@example.test",
                new CreditRequestInput(new BigDecimal("12000.00"), 24));

        assertEquals("client-subject-1", requestsArgumentOwner());
        assertEquals(CreditRequestStatus.PENDING, saved.status());
        assertEquals(CreditChannel.ANGULAR, saved.channel());
        assertEquals(new BigDecimal("12000.00"), saved.amount());
        assertEquals(Instant.parse("2026-12-01T10:00:00Z"), saved.submittedAt());
        verify(eventPublisher).publishEvent(any(CreditDomainEvent.class));
    }

    @Test
    void telegramRequestUsesTheLinkedBankIdentity() {
        when(telegramLinks.findById("chat-42")).thenReturn(Optional.of(
                new TelegramAccountLink("chat-42", "verified-client", clock.instant())));
        when(requests.save(any(CreditRequest.class))).thenAnswer(invocation -> invocation.getArgument(0));

        var saved = service.submitTelegram("chat-42", new CreditRequestInput(new BigDecimal("8000"), 18));

        assertEquals(CreditChannel.TELEGRAM, saved.channel());
        var order = inOrder(requests, eventPublisher);
        order.verify(requests).save(any(CreditRequest.class));
        order.verify(eventPublisher).publishEvent(any(CreditDomainEvent.class));
        var captor = org.mockito.ArgumentCaptor.forClass(CreditRequest.class);
        verify(requests).save(captor.capture());
        assertEquals("verified-client", captor.getValue().getOwnerSubject());
    }

    @Test
    void invalidMcpRequestIsRejectedBeforePersistence() {
        assertThrows(ResponseStatusException.class, () -> service.submitTelegram("chat-42",
                new CreditRequestInput(new BigDecimal("50"), 12)));
        verify(requests, org.mockito.Mockito.never()).save(any(CreditRequest.class));
    }

    @Test
    void telegramSubmissionWithoutAConfirmedLinkIsForbidden() {
        when(telegramLinks.findById("chat-42")).thenReturn(Optional.empty());

        assertThrows(ResponseStatusException.class, () -> service.submitTelegram("chat-42",
                new CreditRequestInput(new BigDecimal("1000.00"), 12)));
    }

    @Test
    void telegramStatusLookupUsesOnlyTheLinkedBankIdentity() {
        when(telegramLinks.findById("chat-42")).thenReturn(Optional.of(
                new TelegramAccountLink("chat-42", "verified-client", clock.instant())));
        when(requests.findAllByOwnerSubjectOrderBySubmittedAtDesc("verified-client"))
                .thenReturn(java.util.List.of(new CreditRequest("CR-TELEGRAM", "verified-client", null,
                        new BigDecimal("8000"), 18, CreditChannel.TELEGRAM, clock.instant())));

        var results = service.findTelegramMine("chat-42");

        assertEquals(1, results.size());
        assertEquals("CR-TELEGRAM", results.getFirst().reference());
        assertEquals("verified-client", results.getFirst().ownerSubject());
    }

    @Test
    void telegramStatusLookupRequiresALinkedChat() {
        when(telegramLinks.findById("chat-42")).thenReturn(Optional.empty());

        assertThrows(ResponseStatusException.class, () -> service.findTelegramMine("chat-42"));
    }

    @Test
    void advisorCannotDecideARequestTwice() {
        CreditRequest request = new CreditRequest("CR-1", "client-1", null,
                new BigDecimal("5000.00"), 12, CreditChannel.ANGULAR, clock.instant());
        request.decide(CreditRequestStatus.APPROVED, "advisor-1", null, clock.instant());
        when(requests.findById("CR-1")).thenReturn(Optional.of(request));

        assertThrows(ResponseStatusException.class, () -> service.decide("CR-1", CreditRequestStatus.REJECTED,
                "motif", "advisor-2"));
        verify(requests).findById("CR-1");
    }

    private String requestsArgumentOwner() {
        var captor = org.mockito.ArgumentCaptor.forClass(CreditRequest.class);
        verify(requests).save(captor.capture());
        return captor.getValue().getOwnerSubject();
    }
}
