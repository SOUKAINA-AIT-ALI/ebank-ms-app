package net.enset.creditservice.service;

import net.enset.creditservice.api.CreditDashboardView;
import net.enset.creditservice.api.CreditRequestInput;
import net.enset.creditservice.api.CreditRequestView;
import net.enset.creditservice.domain.CreditChannel;
import net.enset.creditservice.domain.CreditRequest;
import net.enset.creditservice.domain.CreditRequestStatus;
import net.enset.creditservice.domain.TelegramAccountLink;
import net.enset.creditservice.events.CreditDomainEvent;
import net.enset.creditservice.repository.CreditRequestRepository;
import net.enset.creditservice.repository.TelegramAccountLinkRepository;
import org.springframework.http.HttpStatus;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;
import java.math.BigDecimal;

@Service
public class CreditRequestService {
    private final CreditRequestRepository requests;
    private final TelegramAccountLinkRepository telegramLinks;
    private final ApplicationEventPublisher eventPublisher;
    private final Clock clock;

    @Autowired
    public CreditRequestService(CreditRequestRepository requests, TelegramAccountLinkRepository telegramLinks,
                                ApplicationEventPublisher eventPublisher) {
        this(requests, telegramLinks, eventPublisher, Clock.systemUTC());
    }

    CreditRequestService(CreditRequestRepository requests, TelegramAccountLinkRepository telegramLinks,
                         ApplicationEventPublisher eventPublisher, Clock clock) {
        this.requests = requests;
        this.telegramLinks = telegramLinks;
        this.eventPublisher = eventPublisher;
        this.clock = clock;
    }

    @Transactional
    public CreditRequestView submitAngular(String ownerSubject, String ownerEmail, CreditRequestInput input) {
        return submit(ownerSubject, ownerEmail, input, CreditChannel.ANGULAR);
    }

    @Transactional
    public CreditRequestView submitTelegram(String telegramChatId, CreditRequestInput input) {
        TelegramAccountLink link = telegramLinks.findById(telegramChatId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN,
                        "Ce compte Telegram n’est pas associé à un compte E-Bank."));
        return submit(link.getOwnerSubject(), null, input, CreditChannel.TELEGRAM);
    }

    @Transactional(readOnly = true)
    public List<CreditRequestView> findMine(String ownerSubject) {
        return requests.findAllByOwnerSubjectOrderBySubmittedAtDesc(ownerSubject)
                .stream().map(CreditRequestView::from).toList();
    }

    @Transactional(readOnly = true)
    public List<CreditRequestView> findTelegramMine(String telegramChatId) {
        TelegramAccountLink link = telegramLinks.findById(telegramChatId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN,
                        "Telegram chat is not linked to an E-Bank account."));
        return findMine(link.getOwnerSubject());
    }

    @Transactional(readOnly = true)
    public List<CreditRequestView> findForAdvisor(LocalDate from, LocalDate to) {
        return findByPeriod(from, to).stream().map(CreditRequestView::from).toList();
    }

    @Transactional(readOnly = true)
    public CreditDashboardView dashboard(LocalDate from, LocalDate to) {
        List<CreditRequest> periodRequests = findByPeriod(from, to);
        long pending = periodRequests.stream().filter(r -> r.getStatus() == CreditRequestStatus.PENDING).count();
        long approved = periodRequests.stream().filter(r -> r.getStatus() == CreditRequestStatus.APPROVED).count();
        long rejected = periodRequests.stream().filter(r -> r.getStatus() == CreditRequestStatus.REJECTED).count();
        List<CreditRequest> processed = periodRequests.stream().filter(r -> r.getDecidedAt() != null).toList();
        double averageHours = processed.isEmpty() ? 0 : processed.stream()
                .mapToLong(r -> Duration.between(r.getSubmittedAt(), r.getDecidedAt()).toSeconds())
                .average().orElse(0) / 3600.0;
        return new CreditDashboardView(pending, approved, rejected, averageHours, processed.size());
    }

    @Transactional
    public CreditRequestView decide(String reference, CreditRequestStatus decision, String reason,
                                    String advisorSubject) {
        CreditRequest request = requests.findById(reference)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Demande introuvable."));
        if (decision == CreditRequestStatus.REJECTED && (reason == null || reason.isBlank())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Un motif est obligatoire pour un refus.");
        }
        try {
            request.decide(decision, advisorSubject, reason == null ? null : reason.trim(), Instant.now(clock));
        } catch (IllegalStateException | IllegalArgumentException e) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, e.getMessage(), e);
        }
        CreditRequest saved = requests.save(request);
        eventPublisher.publishEvent(CreditDomainEvent.decided(saved));
        return CreditRequestView.from(saved);
    }

    private CreditRequestView submit(String ownerSubject, String ownerEmail, CreditRequestInput input,
                                     CreditChannel channel) {
        if (ownerSubject == null || ownerSubject.isBlank()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Identité client absente du jeton.");
        }
        if (input == null || input.amount() == null || input.amount().compareTo(new BigDecimal("100.00")) < 0
                || input.durationMonths() < 1 || input.durationMonths() > 360) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Le montant doit etre au moins de 100 DH et la duree doit etre comprise entre 1 et 360 mois.");
        }
        CreditRequest request = new CreditRequest("CR-" + UUID.randomUUID(), ownerSubject, ownerEmail,
                input.amount(), input.durationMonths(), channel, Instant.now(clock));
        CreditRequest saved = requests.save(request);
        eventPublisher.publishEvent(CreditDomainEvent.created(saved));
        return CreditRequestView.from(saved);
    }

    private List<CreditRequest> findByPeriod(LocalDate from, LocalDate to) {
        if (from == null && to == null) {
            return requests.findAllByOrderBySubmittedAtDesc();
        }
        LocalDate start = from == null ? LocalDate.of(1970, 1, 1) : from;
        LocalDate end = to == null ? LocalDate.now(clock) : to;
        if (from != null && to != null && from.isAfter(to)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La date de début doit précéder la date de fin.");
        }
        return requests.findAllBySubmittedAtGreaterThanEqualAndSubmittedAtLessThanOrderBySubmittedAtDesc(
                start.atStartOfDay().toInstant(ZoneOffset.UTC), end.plusDays(1).atStartOfDay().toInstant(ZoneOffset.UTC));
    }
}
