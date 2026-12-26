package net.enset.creditservice.service;

import net.enset.creditservice.api.TelegramLinkCodeView;
import net.enset.creditservice.domain.TelegramAccountLink;
import net.enset.creditservice.domain.TelegramLinkCode;
import net.enset.creditservice.repository.TelegramAccountLinkRepository;
import net.enset.creditservice.repository.TelegramLinkCodeRepository;
import org.springframework.http.HttpStatus;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;

@Service
public class TelegramLinkService {
    private static final Duration CODE_LIFETIME = Duration.ofMinutes(10);
    private final TelegramLinkCodeRepository codes;
    private final TelegramAccountLinkRepository links;
    private final Clock clock;
    private final SecureRandom random = new SecureRandom();

    @Autowired
    public TelegramLinkService(TelegramLinkCodeRepository codes, TelegramAccountLinkRepository links) {
        this(codes, links, Clock.systemUTC());
    }

    TelegramLinkService(TelegramLinkCodeRepository codes, TelegramAccountLinkRepository links, Clock clock) {
        this.codes = codes;
        this.links = links;
        this.clock = clock;
    }

    @Transactional
    public TelegramLinkCodeView createCode(String ownerSubject) {
        Instant expiry = Instant.now(clock).plus(CODE_LIFETIME);
        for (int attempt = 0; attempt < 5; attempt++) {
            String code = String.format("%06d", random.nextInt(1_000_000));
            if (!codes.existsById(code)) {
                codes.save(new TelegramLinkCode(code, ownerSubject, expiry));
                return new TelegramLinkCodeView(code, expiry);
            }
        }
        throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                "Impossible de générer un code de liaison. Réessayez.");
    }

    @Transactional
    public void link(String code, String telegramChatId) {
        Instant now = Instant.now(clock);
        TelegramLinkCode linkCode = codes.findById(code)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Code de liaison invalide."));
        if (!linkCode.isUsableAt(now)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Ce code a expiré ou a déjà été utilisé.");
        }
        if (telegramChatId == null || telegramChatId.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Identifiant Telegram manquant.");
        }
        links.findById(telegramChatId).ifPresent(existing -> {
            if (!existing.getOwnerSubject().equals(linkCode.getOwnerSubject())) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "Ce compte Telegram est deja associe a un autre client E-Bank.");
            }
        });
        linkCode.consume(now);
        codes.save(linkCode);
        links.deleteByOwnerSubject(linkCode.getOwnerSubject());
        links.save(new TelegramAccountLink(telegramChatId, linkCode.getOwnerSubject(), now));
    }
}
