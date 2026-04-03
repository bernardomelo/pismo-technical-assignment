package com.pismo.credit.service;

import com.pismo.credit.BaseIntegrationTest;
import com.pismo.credit.dto.CreateAccountRequest;
import com.pismo.credit.entity.Account;
import com.pismo.credit.exception.AccountNotFoundException;
import com.pismo.credit.exception.DuplicateDocumentNumberException;
import com.pismo.credit.repository.AccountRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.UUID;

import static org.assertj.core.api.Assertions.*;

class AccountServiceIT extends BaseIntegrationTest {

    @Autowired
    private AccountService accountService;

    @Autowired
    private AccountRepository accountRepository;

    @BeforeEach
    void cleanUp() {
        accountRepository.deleteAll();
    }

    @Test
    void createAccount_shouldPersistAndReturnAccount() {
        CreateAccountRequest request = new CreateAccountRequest();
        request.setDocumentNumber("12345678900");

        Account result = accountService.createAccount(request);

        assertThat(result.getId()).isNotNull();
        assertThat(result.getDocumentNumber()).isEqualTo("12345678900");
        assertThat(result.getCreatedAt()).isNotNull();
    }

    @Test
    void createAccount_shouldBeRetrievableAfterCreation() {
        CreateAccountRequest request = new CreateAccountRequest();
        request.setDocumentNumber("12345678900");

        Account created = accountService.createAccount(request);
        Account retrieved = accountService.getAccount(created.getId());

        assertThat(retrieved.getId()).isEqualTo(created.getId());
        assertThat(retrieved.getDocumentNumber()).isEqualTo("12345678900");
    }

    @Test
    void createAccount_shouldThrow_whenDocumentNumberAlreadyExists() {
        CreateAccountRequest request = new CreateAccountRequest();
        request.setDocumentNumber("12345678900");

        accountService.createAccount(request);

        assertThatThrownBy(() -> accountService.createAccount(request))
                .isInstanceOf(DuplicateDocumentNumberException.class)
                .hasMessageContaining("12345678900");
    }

    @Test
    void getAccount_shouldThrowAccountNotFoundException_whenNotExists() {
        UUID randomId = UUID.randomUUID();

        assertThatThrownBy(() -> accountService.getAccount(randomId))
                .isInstanceOf(AccountNotFoundException.class)
                .hasMessageContaining(randomId.toString());
    }
}