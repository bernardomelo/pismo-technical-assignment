package com.pismo.credit.repository;

import com.pismo.credit.BaseIntegrationTest;
import com.pismo.credit.entity.Account;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;

class AccountRepositoryIT extends BaseIntegrationTest {

    @Autowired
    private AccountRepository accountRepository;

    @BeforeEach
    void cleanUp() {
        accountRepository.deleteAll();
    }

    @Test
    void save_shouldPersistAccount() {
        Account account = Account.builder()
                .documentNumber("12345678900")
                .build();

        Account saved = accountRepository.save(account);

        assertThat(saved.getId()).isNotNull();
        assertThat(saved.getDocumentNumber()).isEqualTo("12345678900");
    }

    @Test
    void save_shouldPopulateCreatedAt() {
        Account account = Account.builder()
                .documentNumber("12345678900")
                .build();

        Account saved = accountRepository.save(account);

        assertThat(saved.getCreatedAt()).isNotNull();
        assertThat(saved.getUpdatedAt()).isNotNull();
    }

    @Test
    void findById_shouldReturnAccount_whenExists() {
        Account account = Account.builder()
                .documentNumber("12345678900")
                .build();
        Account saved = accountRepository.save(account);

        Optional<Account> result = accountRepository.findById(saved.getId());

        assertThat(result).isPresent();
        assertThat(result.get().getDocumentNumber()).isEqualTo("12345678900");
    }

    @Test
    void findById_shouldReturnEmpty_whenNotExists() {
        Optional<Account> result = accountRepository.findById(UUID.randomUUID());

        assertThat(result).isEmpty();
    }

    @Test
    void save_shouldFail_whenDocumentNumberIsNull() {
        Account account = Account.builder().build();

        assertThatThrownBy(() -> accountRepository.saveAndFlush(account))
                .isInstanceOf(DataIntegrityViolationException.class);
    }
}