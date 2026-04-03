package com.pismo.credit.repository;

import com.pismo.credit.BaseIntegrationTest;
import com.pismo.credit.entity.Account;
import com.pismo.credit.entity.Transaction;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;

import java.math.BigDecimal;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;

class TransactionRepositoryIT extends BaseIntegrationTest {

    @Autowired
    private TransactionRepository transactionRepository;

    @Autowired
    private AccountRepository accountRepository;

    private Account savedAccount;

    @BeforeEach
    void cleanUp() {
        transactionRepository.deleteAll();
        accountRepository.deleteAll();

        savedAccount = accountRepository.save(Account.builder()
                .documentNumber("12345678900")
                .build());
    }

    @Test
    void save_shouldPersistTransaction() {
        Transaction transaction = Transaction.builder()
                .accountId(savedAccount.getId())
                .operationTypeId(1)
                .amount(new BigDecimal("-50.00"))
                .build();

        Transaction saved = transactionRepository.save(transaction);

        assertThat(saved.getId()).isNotNull();
        assertThat(saved.getAmount()).isEqualByComparingTo("-50.00");
        assertThat(saved.getEventDate()).isNotNull();
    }

    @Test
    void findByAccountId_shouldReturnTransactions_forCorrectAccount() {
        transactionRepository.save(Transaction.builder()
                .accountId(savedAccount.getId())
                .operationTypeId(1)
                .amount(new BigDecimal("-50.00"))
                .build());

        transactionRepository.save(Transaction.builder()
                .accountId(savedAccount.getId())
                .operationTypeId(4)
                .amount(new BigDecimal("200.00"))
                .build());

        Page<Transaction> results = transactionRepository.findByAccountId(savedAccount.getId(), PageRequest.of(0, 20));

        assertThat(results.getTotalElements()).isEqualTo(2);
    }

    @Test
    void findByAccountId_shouldReturnEmpty_whenNoTransactions() {
        Page<Transaction> results = transactionRepository.findByAccountId(UUID.randomUUID(), PageRequest.of(0, 20));

        assertThat(results.getContent()).isEmpty();
    }

    @Test
    void findByAccountId_shouldNotReturnTransactions_fromOtherAccounts() {
        Account otherAccount = accountRepository.save(Account.builder()
                .documentNumber("09876543211")
                .build());

        transactionRepository.save(Transaction.builder()
                .accountId(savedAccount.getId())
                .operationTypeId(1)
                .amount(new BigDecimal("-50.00"))
                .build());

        Page<Transaction> results = transactionRepository.findByAccountId(otherAccount.getId(), PageRequest.of(0, 20));

        assertThat(results.getContent()).isEmpty();
    }

    @Test
    void save_shouldFail_whenAccountDoesNotExist() {
        Transaction transaction = Transaction.builder()
                .accountId(UUID.randomUUID())
                .operationTypeId(1)
                .amount(new BigDecimal("-50.00"))
                .build();

        assertThatThrownBy(() -> transactionRepository.saveAndFlush(transaction))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void save_shouldPreserveNegativeAmount() {
        Transaction transaction = Transaction.builder()
                .accountId(savedAccount.getId())
                .operationTypeId(1)
                .amount(new BigDecimal("-50.00"))
                .build();

        Transaction saved = transactionRepository.save(transaction);

        assertThat(saved.getAmount()).isEqualByComparingTo("-50.00");
    }
}