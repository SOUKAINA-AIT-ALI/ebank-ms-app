package net.enset.creditservice.repository;

import net.enset.creditservice.domain.CreditRequest;
import net.enset.creditservice.domain.CreditRequestStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface CreditRequestRepository extends JpaRepository<CreditRequest, String> {
    List<CreditRequest> findAllByOwnerSubjectOrderBySubmittedAtDesc(String ownerSubject);

    List<CreditRequest> findAllBySubmittedAtGreaterThanEqualAndSubmittedAtLessThanOrderBySubmittedAtDesc(
            Instant from, Instant to);

    List<CreditRequest> findAllByOrderBySubmittedAtDesc();

    Optional<CreditRequest> findByReferenceAndOwnerSubject(String reference, String ownerSubject);
}
