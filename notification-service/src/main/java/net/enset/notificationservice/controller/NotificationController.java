package net.enset.notificationservice.controller;

import net.enset.notificationservice.api.NotificationView;
import net.enset.notificationservice.repository.NotificationRepository;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/notifications")
public class NotificationController {
    private final NotificationRepository notifications;

    public NotificationController(NotificationRepository notifications) {
        this.notifications = notifications;
    }

    @GetMapping("/mine")
    public List<NotificationView> mine(JwtAuthenticationToken user) {
        return notifications.findAllByOwnerSubjectOrderByCreatedAtDesc(user.getToken().getSubject())
                .stream().map(NotificationView::from).toList();
    }
}
