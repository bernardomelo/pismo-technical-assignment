package com.pismo.credit.service;

import com.pismo.credit.dto.CreateAccountRequest;
import com.pismo.credit.entity.Account;
import com.pismo.credit.exception.AccountNotFoundException;
import com.pismo.credit.exception.DuplicateDocumentNumberException;
import com.pismo.credit.repository.AccountRepository;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AccountService {

    private static final Logger log = LoggerFactory.getLogger(AccountService.class);

    private final AccountRepository accountRepository;

    @Transactional
    public Account createAccount(CreateAccountRequest request) {
        log.info("Creating account");
        try {
            Account account = Account.builder()
                    .documentNumber(request.getDocumentNumber())
                    .build();
            Account saved = accountRepository.saveAndFlush(account);
            log.info("Account created with id {}", saved.getId());
            return saved;
        } catch (DataIntegrityViolationException e) {
            throw new DuplicateDocumentNumberException(request.getDocumentNumber());
        }
    }

    @Transactional(readOnly = true)
    public Account getAccount(UUID accountId) {
        log.info("Fetching account {}", accountId);
        return accountRepository.findById(accountId)
                .orElseThrow(() -> new AccountNotFoundException(accountId));
    }
}