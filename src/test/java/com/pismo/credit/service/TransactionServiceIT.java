package com.pismo.credit.service;

import com.pismo.credit.BaseIntegrationTest;
import com.pismo.credit.dto.CreateAccountRequest;
import com.pismo.credit.dto.CreateTransactionRequest;
import com.pismo.credit.entity.Account;
import com.pismo.credit.entity.Transaction;
import com.pismo.credit.exception.AccountNotFoundException;
import com.pismo.credit.exception.OperationTypeNotFoundException;
import com.pismo.credit.repository.AccountRepository;
import com.pismo.credit.repository.TransactionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;

import java.math.BigDecimal;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;

class TransactionServiceIT extends BaseIntegrationTest {

    @Autowired
    private TransactionService transactionService;

    @Autowired
    private AccountService accountService;

    @Autowired
    private AccountRepository accountRepository;

    @Autowired
    private TransactionRepository transactionRepository;

    private Account account;

    @BeforeEach
    void setUp() {
        transactionRepository.deleteAll();
        accountRepository.deleteAll();

        CreateAccountRequest accountRequest = new CreateAccountRequest();
        accountRequest.setDocumentNumber("12345678900");
        account = accountService.createAccount(accountRequest);
    }

    // -------------------------
    // Amount sign tests — real DB
    // -------------------------

    @Test
    void processTransaction_compraAVista_shouldStoreNegativeAmount() {
        CreateTransactionRequest request = buildRequest(account.getId(), 1, "50.00");

        Transaction result = transactionService.processTransaction(request);

        assertThat(result.getAmount()).isEqualByComparingTo("-50.00");
    }

    @Test
    void processTransaction_compraParcelada_shouldStoreNegativeAmount() {
        CreateTransactionRequest request = buildRequest(account.getId(), 2, "100.00");

        Transaction result = transactionService.processTransaction(request);

        assertThat(result.getAmount()).isEqualByComparingTo("-100.00");
    }

    @Test
    void processTransaction_saque_shouldStoreNegativeAmount() {
        CreateTransactionRequest request = buildRequest(account.getId(), 3, "75.00");

        Transaction result = transactionService.processTransaction(request);

        assertThat(result.getAmount()).isEqualByComparingTo("-75.00");
    }

    @Test
    void processTransaction_pagamento_shouldStorePositiveAmount() {
        CreateTransactionRequest request = buildRequest(account.getId(), 4, "200.00");

        Transaction result = transactionService.processTransaction(request);

        assertThat(result.getAmount()).isEqualByComparingTo("200.00");
    }

    @Test
    void processTransaction_shouldPersistTransaction() {
        CreateTransactionRequest request = buildRequest(account.getId(), 1, "50.00");

        Transaction result = transactionService.processTransaction(request);

        assertThat(result.getId()).isNotNull();
        assertThat(result.getEventDate()).isNotNull();
        assertThat(result.getAccountId()).isEqualTo(account.getId());
        assertThat(result.getOperationTypeId()).isEqualTo(1);
    }

    @Test
    void processTransaction_shouldThrow_whenAccountNotFound() {
        UUID randomId = UUID.randomUUID();
        CreateTransactionRequest request = buildRequest(randomId, 1, "50.00");

        assertThatThrownBy(() -> transactionService.processTransaction(request))
                .isInstanceOf(AccountNotFoundException.class)
                .hasMessageContaining(randomId.toString());
    }

    @Test
    void processTransaction_shouldThrow_whenOperationTypeNotFound() {
        CreateTransactionRequest request = buildRequest(account.getId(), 99, "50.00");

        assertThatThrownBy(() -> transactionService.processTransaction(request))
                .isInstanceOf(OperationTypeNotFoundException.class)
                .hasMessageContaining("99");
    }

    // -------------------------
    // Get transactions tests
    // -------------------------

    @Test
    void getTransactions_withAccountId_shouldReturnOnlyAccountTransactions() {
        transactionService.processTransaction(buildRequest(account.getId(), 1, "50.00"));
        transactionService.processTransaction(buildRequest(account.getId(), 4, "200.00"));

        Page<Transaction> results = transactionService.getTransactions(account.getId(), PageRequest.of(0, 20));

        assertThat(results.getTotalElements()).isEqualTo(2);
        assertThat(results.getContent()).allMatch(t -> t.getAccountId().equals(account.getId()));
    }

    @Test
    void getTransactions_withoutAccountId_shouldReturnAllTransactions() {
        transactionService.processTransaction(buildRequest(account.getId(), 1, "50.00"));
        transactionService.processTransaction(buildRequest(account.getId(), 4, "200.00"));

        Page<Transaction> results = transactionService.getTransactions(null, PageRequest.of(0, 20));

        assertThat(results.getTotalElements()).isEqualTo(2);
    }

    @Test
    void getTransactions_withAccountId_unknownAccount_shouldReturnEmptyPage() {
        Page<Transaction> results = transactionService.getTransactions(UUID.randomUUID(), PageRequest.of(0, 20));

        assertThat(results.getContent()).isEmpty();
        assertThat(results.getTotalElements()).isEqualTo(0);
    }

    @Test
    void getTransactions_withAccountId_noTransactions_shouldReturnEmptyPage() {
        Page<Transaction> results = transactionService.getTransactions(account.getId(), PageRequest.of(0, 20));

        assertThat(results.getContent()).isEmpty();
    }

    // -------------------------
    // Helper
    // -------------------------

    private CreateTransactionRequest buildRequest(UUID accountId, Integer operationTypeId, String amount) {
        CreateTransactionRequest request = new CreateTransactionRequest();
        request.setAccountId(accountId);
        request.setOperationTypeId(operationTypeId);
        request.setAmount(new BigDecimal(amount));
        return request;
    }
}