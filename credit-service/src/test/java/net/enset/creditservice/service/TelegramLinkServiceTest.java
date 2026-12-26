package net.enset.creditservice.service;

import net.enset.creditservice.domain.TelegramLinkCode;
import net.enset.creditservice.repository.TelegramAccountLinkRepository;
import net.enset.creditservice.repository.TelegramLinkCodeRepository;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class TelegramLinkServiceTest {
    private final TelegramLinkCodeRepository codes = mock(TelegramLinkCodeRepository.class);
    private final TelegramAccountLinkRepository links = mock(TelegramAccountLinkRepository.class);
    private final Clock clock = Clock.fixed(Instant.parse("2026-12-01T10:00:00Z"), ZoneOffset.UTC);
    private final TelegramLinkService service = new TelegramLinkService(codes, links, clock);

    @Test
    void expiredCodeDoesNotLinkTelegramAccount() {
        when(codes.findById("123456")).thenReturn(Optional.of(
                new TelegramLinkCode("123456", "client-1", clock.instant().minusSeconds(1))));

        assertThrows(ResponseStatusException.class, () -> service.link("123456", "telegram-42"));
        verify(links, never()).save(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void validCodeIsConsumedAndBoundToTelegramChat() {
        TelegramLinkCode code = new TelegramLinkCode("123456", "client-1", clock.instant().plusSeconds(60));
        when(codes.findById("123456")).thenReturn(Optional.of(code));

        service.link("123456", "telegram-42");

        verify(codes).save(code);
        verify(links).deleteByOwnerSubject("client-1");
        verify(links).save(org.mockito.ArgumentMatchers.argThat(link ->
                link.getTelegramChatId().equals("telegram-42") && link.getOwnerSubject().equals("client-1")));
    }
}
