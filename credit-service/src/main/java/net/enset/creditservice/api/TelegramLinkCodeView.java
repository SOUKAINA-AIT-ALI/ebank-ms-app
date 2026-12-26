package net.enset.creditservice.api;

import java.time.Instant;

public record TelegramLinkCodeView(String code, Instant expiresAt) {
}
