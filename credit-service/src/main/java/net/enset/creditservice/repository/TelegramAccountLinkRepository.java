package net.enset.creditservice.repository;

import net.enset.creditservice.domain.TelegramAccountLink;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface TelegramAccountLinkRepository extends JpaRepository<TelegramAccountLink, String> {
    Optional<TelegramAccountLink> findByOwnerSubject(String ownerSubject);

    void deleteByOwnerSubject(String ownerSubject);
}
