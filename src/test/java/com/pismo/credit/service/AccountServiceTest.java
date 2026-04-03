package com.pismo.credit.service;

import com.pismo.credit.dto.CreateAccountRequest;
import com.pismo.credit.entity.Account;
import com.pismo.credit.exception.AccountNotFoundException;
import com.pismo.credit.exception.DuplicateDocumentNumberException;
import com.pismo.credit.repository.AccountRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AccountServiceTest {

    @Mock
    private AccountRepository accountRepository;

    @InjectMocks
    private AccountService accountService;

    private Account mockAccount;

    @BeforeEach
    void setUp() {
        mockAccount = Account.builder()
                .id(UUID.randomUUID())
                .documentNumber("12345678900")
                .build();
    }

    @Test
    void createAccount_shouldThrow_whenDocumentNumberAlreadyExists() {
        CreateAccountRequest request = new CreateAccountRequest();
        request.setDocumentNumber("12345678900");

        when(accountRepository.saveAndFlush(any(Account.class))).thenThrow(DataIntegrityViolationException.class);

        assertThatThrownBy(() -> accountService.createAccount(request))
                .isInstanceOf(DuplicateDocumentNumberException.class)
                .hasMessageContaining("12345678900");
    }

    @Test
    void createAccount_shouldReturnSavedAccount() {
        CreateAccountRequest request = new CreateAccountRequest();
        request.setDocumentNumber("12345678900");

        when(accountRepository.saveAndFlush(any(Account.class))).thenReturn(mockAccount);

        Account result = accountService.createAccount(request);

        assertThat(result).isNotNull();
        assertThat(result.getDocumentNumber()).isEqualTo("12345678900");
    }

    @Test
    void createAccount_shouldCallRepositorySave() {
        CreateAccountRequest request = new CreateAccountRequest();
        request.setDocumentNumber("12345678900");

        when(accountRepository.saveAndFlush(any(Account.class))).thenReturn(mockAccount);

        accountService.createAccount(request);

        verify(accountRepository, times(1)).saveAndFlush(any(Account.class));
    }

    @Test
    void createAccount_shouldPersistDocumentNumber() {
        CreateAccountRequest request = new CreateAccountRequest();
        request.setDocumentNumber("12345678900");

        when(accountRepository.saveAndFlush(any(Account.class))).thenAnswer(i -> i.getArgument(0));

        Account result = accountService.createAccount(request);

        assertThat(result.getDocumentNumber()).isEqualTo("12345678900");
    }

    @Test
    void getAccount_shouldReturnAccount_whenExists() {
        UUID accountId = mockAccount.getId();
        when(accountRepository.findById(accountId)).thenReturn(Optional.of(mockAccount));

        Account result = accountService.getAccount(accountId);

        assertThat(result).isNotNull();
        assertThat(result.getId()).isEqualTo(accountId);
        assertThat(result.getDocumentNumber()).isEqualTo("12345678900");
    }

    @Test
    void getAccount_shouldThrowAccountNotFoundException_whenNotExists() {
        UUID randomId = UUID.randomUUID();
        when(accountRepository.findById(randomId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> accountService.getAccount(randomId))
                .isInstanceOf(AccountNotFoundException.class)
                .hasMessageContaining(randomId.toString());
    }
}