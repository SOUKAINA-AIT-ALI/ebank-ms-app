package net.enset.ebankservice.services;

import net.enset.ebankservice.entities.BankAccount;
import net.enset.ebankservice.feign.CustomerRestClient;
import net.enset.ebankservice.model.Customer;
import net.enset.ebankservice.repository.BankAccountRepository;
import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpToolParam;
import org.springframework.stereotype.Service;

import java.util.Date;
import java.util.List;
import java.util.UUID;

@Service
public class EbankService {
    private BankAccountRepository accountRepository;
    private CustomerRestClient customerRestClient;  // ← NOUVEAU

    public EbankService(BankAccountRepository accountRepository,
                        CustomerRestClient customerRestClient) {  // ← MODIFIÉ
        this.accountRepository = accountRepository;
        this.customerRestClient = customerRestClient;
    }

    @McpTool(description = "Get all Bank accounts")
    public List<BankAccount> getAllBankAccounts() {
        return accountRepository.findAll();
    }

    @McpTool(description = "Get a bank account by id")
    public BankAccount getBankAccountById(
            @McpToolParam(description = "The bank account id") String id) {

        BankAccount bankAccount = accountRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Account not found"));

        // ← NOUVEAU : on enrichit le compte avec les infos du client via Feign
        bankAccount.setCustomer(
                customerRestClient.getCustomerById(bankAccount.getCustomerId()));
        return bankAccount;
    }

    @McpTool(description = "Save a new bank Account")
    public BankAccount save(
            @McpToolParam(description = "The bank account to save (balance, type, customerId)")
            BankAccount bankAccount) {
        try {
            // ← NOUVEAU : on vérifie que le client existe avant de créer le compte
            Customer customer = customerRestClient.getCustomerById(bankAccount.getCustomerId());
            bankAccount.setId(UUID.randomUUID().toString());
            bankAccount.setCreatedAt(new Date());
            return accountRepository.save(bankAccount);
        } catch (Exception e) {
            throw new RuntimeException(e.getMessage());
        }
    }
}