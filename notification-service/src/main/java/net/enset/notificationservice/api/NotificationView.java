package net.enset.notificationservice.api;

import net.enset.notificationservice.domain.Notification;

import java.time.Instant;

public record NotificationView(String eventId, String creditReference, String status, String message,
                               Instant createdAt) {
    public static NotificationView from(Notification notification) {
        return new NotificationView(notification.getEventId(), notification.getCreditReference(),
                notification.getStatus(), notification.getMessage(), notification.getCreatedAt());
    }
}
