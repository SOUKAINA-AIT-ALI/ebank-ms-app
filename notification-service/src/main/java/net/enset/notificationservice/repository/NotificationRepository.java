package net.enset.notificationservice.repository;

import net.enset.notificationservice.domain.Notification;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface NotificationRepository extends JpaRepository<Notification, String> {
    List<Notification> findAllByOwnerSubjectOrderByCreatedAtDesc(String ownerSubject);
}
