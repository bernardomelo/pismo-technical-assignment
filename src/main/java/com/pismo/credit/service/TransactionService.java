package com.pismo.credit.service;

import com.pismo.credit.dto.CreateTransactionRequest;
import com.pismo.credit.entity.OperationType;
import com.pismo.credit.entity.Transaction;
import com.pismo.credit.exception.AccountNotFoundException;
import com.pismo.credit.exception.OperationTypeNotFoundException;
import com.pismo.credit.repository.AccountRepository;
import com.pismo.credit.repository.OperationTypeRepository;
import com.pismo.credit.repository.TransactionRepository;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.math.BigDecimal;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class TransactionService {

    private static final Logger log = LoggerFactory.getLogger(TransactionService.class);

    private final AccountRepository accountRepository;
    private final OperationTypeRepository operationTypeRepository;
    private final TransactionRepository transactionRepository;

    @Transactional
    public Transaction processTransaction(CreateTransactionRequest request) {
        log.info("Processing transaction for account {} with operation type {}",
                request.getAccountId(), request.getOperationTypeId());

        if (!accountRepository.existsById(request.getAccountId())) {
            throw new AccountNotFoundException(request.getAccountId());
        }

        OperationType operationType = operationTypeRepository.findById(request.getOperationTypeId())
                .orElseThrow(() -> new OperationTypeNotFoundException(request.getOperationTypeId()));

        BigDecimal amount = resolveAmount(request.getAmount(), operationType);

        Transaction transaction = Transaction.builder()
                .accountId(request.getAccountId())
                .operationTypeId(request.getOperationTypeId())
                .amount(amount)
                .build();

        Transaction saved = transactionRepository.save(transaction);
        log.info("Transaction {} saved with amount {}", saved.getId(), saved.getAmount());
        return saved;
    }

    @Transactional(readOnly = true)
    public Page<Transaction> getTransactions(UUID accountId, Pageable pageable) {
        Page<Transaction> page = accountId == null
                ? transactionRepository.findAll(pageable)
                : transactionRepository.findByAccountId(accountId, pageable);
        log.info("Fetched {} transactions (page {}/{}){}",
                page.getNumberOfElements(), pageable.getPageNumber() + 1, page.getTotalPages(),
                accountId == null ? "" : " for account " + accountId);
        return page;
    }

    private BigDecimal resolveAmount(BigDecimal amount, OperationType operationType) {
        return operationType.getIsDebit() ? amount.negate() : amount;
    }
}