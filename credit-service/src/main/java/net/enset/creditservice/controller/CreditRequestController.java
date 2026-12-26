package net.enset.creditservice.controller;

import jakarta.validation.Valid;
import net.enset.creditservice.api.CreditDashboardView;
import net.enset.creditservice.api.CreditDecisionInput;
import net.enset.creditservice.api.CreditRequestInput;
import net.enset.creditservice.api.CreditRequestView;
import net.enset.creditservice.api.TelegramLinkCodeView;
import net.enset.creditservice.domain.CreditRequestStatus;
import net.enset.creditservice.service.CreditRequestService;
import net.enset.creditservice.service.TelegramLinkService;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/credit-requests")
public class CreditRequestController {
    private final CreditRequestService creditRequests;
    private final TelegramLinkService telegramLinks;

    public CreditRequestController(CreditRequestService creditRequests, TelegramLinkService telegramLinks) {
        this.creditRequests = creditRequests;
        this.telegramLinks = telegramLinks;
    }

    @PostMapping
    public CreditRequestView submit(@Valid @RequestBody CreditRequestInput input, JwtAuthenticationToken user) {
        return creditRequests.submitAngular(user.getToken().getSubject(),
                user.getToken().getClaimAsString("email"), input);
    }

    @GetMapping("/mine")
    public List<CreditRequestView> mine(JwtAuthenticationToken user) {
        return creditRequests.findMine(user.getToken().getSubject());
    }

    @PostMapping("/telegram/link-codes")
    public TelegramLinkCodeView createTelegramLinkCode(JwtAuthenticationToken user) {
        return telegramLinks.createCode(user.getToken().getSubject());
    }

    @GetMapping("/advisor")
    public List<CreditRequestView> advisorRequests(
            @RequestParam(required = false) LocalDate from,
            @RequestParam(required = false) LocalDate to) {
        return creditRequests.findForAdvisor(from, to);
    }

    @GetMapping("/advisor/dashboard")
    public CreditDashboardView dashboard(
            @RequestParam(required = false) LocalDate from,
            @RequestParam(required = false) LocalDate to) {
        return creditRequests.dashboard(from, to);
    }

    @PostMapping("/advisor/{reference}/decision")
    public CreditRequestView decide(@PathVariable String reference,
                                    @Valid @RequestBody CreditDecisionInput decision,
                                    JwtAuthenticationToken advisor) {
        if (decision.status() == CreditRequestStatus.PENDING) {
            throw new org.springframework.web.server.ResponseStatusException(
                    org.springframework.http.HttpStatus.BAD_REQUEST, "Choisis Accepter ou Refuser.");
        }
        return creditRequests.decide(reference, decision.status(), decision.reason(),
                advisor.getToken().getSubject());
    }
}
