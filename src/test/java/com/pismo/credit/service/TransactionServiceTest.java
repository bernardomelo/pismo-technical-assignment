package com.pismo.credit.service;

import com.pismo.credit.dto.CreateTransactionRequest;
import com.pismo.credit.entity.OperationType;
import com.pismo.credit.entity.Transaction;
import com.pismo.credit.exception.AccountNotFoundException;
import com.pismo.credit.exception.OperationTypeNotFoundException;
import com.pismo.credit.repository.AccountRepository;
import com.pismo.credit.repository.OperationTypeRepository;
import com.pismo.credit.repository.TransactionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;


import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TransactionServiceTest {

    @Mock
    private AccountRepository accountRepository;

    @Mock
    private OperationTypeRepository operationTypeRepository;

    @Mock
    private TransactionRepository transactionRepository;

    @InjectMocks
    private TransactionService transactionService;

    private UUID accountId;
    private OperationType debitType;
    private OperationType paymentType;

    @BeforeEach
    void setUp() {
        accountId = UUID.randomUUID();

        debitType = OperationType.builder()
                .id(1)
                .description("COMPRA A VISTA")
                .isDebit(true)
                .build();

        paymentType = OperationType.builder()
                .id(4)
                .description("PAGAMENTO")
                .isDebit(false)
                .build();
    }

    // -------------------------
    // Amount sign tests
    // -------------------------

    @Test
    void processTransaction_shouldThrow_whenAccountNotFound() {
        UUID unknownId = UUID.randomUUID();
        CreateTransactionRequest request = buildRequest(unknownId, 1, "50.00");

        when(accountRepository.existsById(unknownId)).thenReturn(false);

        assertThatThrownBy(() -> transactionService.processTransaction(request))
                .isInstanceOf(AccountNotFoundException.class)
                .hasMessageContaining(unknownId.toString());
    }

    @Test
    void processTransaction_debitType_shouldStoreNegativeAmount() {
        CreateTransactionRequest request = buildRequest(accountId, 1, "50.00");

        when(accountRepository.existsById(accountId)).thenReturn(true);
        when(operationTypeRepository.findById(1)).thenReturn(Optional.of(debitType));
        when(transactionRepository.save(any(Transaction.class))).thenAnswer(i -> i.getArgument(0));

        Transaction result = transactionService.processTransaction(request);

        assertThat(result.getAmount()).isEqualByComparingTo("-50.00");
    }

    @Test
    void processTransaction_compraParcelada_shouldStoreNegativeAmount() {
        OperationType compraParcelada = OperationType.builder()
                .id(2).description("COMPRA PARCELADA").isDebit(true).build();

        CreateTransactionRequest request = buildRequest(accountId, 2, "100.00");

        when(accountRepository.existsById(accountId)).thenReturn(true);
        when(operationTypeRepository.findById(2)).thenReturn(Optional.of(compraParcelada));
        when(transactionRepository.save(any(Transaction.class))).thenAnswer(i -> i.getArgument(0));

        Transaction result = transactionService.processTransaction(request);

        assertThat(result.getAmount()).isEqualByComparingTo("-100.00");
    }

    @Test
    void processTransaction_saque_shouldStoreNegativeAmount() {
        OperationType saque = OperationType.builder()
                .id(3).description("SAQUE").isDebit(true).build();

        CreateTransactionRequest request = buildRequest(accountId, 3, "75.00");

        when(accountRepository.existsById(accountId)).thenReturn(true);
        when(operationTypeRepository.findById(3)).thenReturn(Optional.of(saque));
        when(transactionRepository.save(any(Transaction.class))).thenAnswer(i -> i.getArgument(0));

        Transaction result = transactionService.processTransaction(request);

        assertThat(result.getAmount()).isEqualByComparingTo("-75.00");
    }

    @Test
    void processTransaction_paymentType_shouldStorePositiveAmount() {
        CreateTransactionRequest request = buildRequest(accountId, 4, "200.00");

        when(accountRepository.existsById(accountId)).thenReturn(true);
        when(operationTypeRepository.findById(4)).thenReturn(Optional.of(paymentType));
        when(transactionRepository.save(any(Transaction.class))).thenAnswer(i -> i.getArgument(0));

        Transaction result = transactionService.processTransaction(request);

        assertThat(result.getAmount()).isEqualByComparingTo("200.00");
    }

    // -------------------------
    // Saved fields tests
    // -------------------------

    @Test
    void processTransaction_shouldSaveCorrectFields() {
        CreateTransactionRequest request = buildRequest(accountId, 1, "50.00");

        when(accountRepository.existsById(accountId)).thenReturn(true);
        when(operationTypeRepository.findById(1)).thenReturn(Optional.of(debitType));

        ArgumentCaptor<Transaction> captor = ArgumentCaptor.forClass(Transaction.class);
        when(transactionRepository.save(captor.capture())).thenAnswer(i -> i.getArgument(0));

        transactionService.processTransaction(request);

        Transaction saved = captor.getValue();
        assertThat(saved.getAccountId()).isEqualTo(accountId);
        assertThat(saved.getOperationTypeId()).isEqualTo(1);
        assertThat(saved.getAmount()).isEqualByComparingTo("-50.00");
    }

    // -------------------------
    // Validation tests
    // -------------------------

    @Test
    void processTransaction_shouldThrow_whenOperationTypeNotFound() {
        CreateTransactionRequest request = buildRequest(accountId, 99, "50.00");

        when(accountRepository.existsById(accountId)).thenReturn(true);
        when(operationTypeRepository.findById(99)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> transactionService.processTransaction(request))
                .isInstanceOf(OperationTypeNotFoundException.class)
                .hasMessageContaining("99");
    }

    // -------------------------
    // Get transactions tests
    // -------------------------

    @Test
    void getTransactions_withoutAccountId_shouldReturnAllTransactions() {
        Transaction t = Transaction.builder()
                .id(UUID.randomUUID()).accountId(accountId)
                .operationTypeId(1).amount(new BigDecimal("-50.00")).build();
        Page<Transaction> page = new PageImpl<>(List.of(t));

        when(transactionRepository.findAll(any(Pageable.class))).thenReturn(page);

        Page<Transaction> result = transactionService.getTransactions(null, PageRequest.of(0, 20));

        assertThat(result.getContent()).hasSize(1);
        assertThat(result.getTotalElements()).isEqualTo(1);
        verify(transactionRepository).findAll(any(Pageable.class));
        verify(transactionRepository, never()).findByAccountId(any(), any(Pageable.class));
    }

    @Test
    void getTransactions_withAccountId_shouldFilterByAccount() {
        Transaction t = Transaction.builder()
                .id(UUID.randomUUID()).accountId(accountId)
                .operationTypeId(1).amount(new BigDecimal("-50.00")).build();
        Page<Transaction> page = new PageImpl<>(List.of(t));

        when(transactionRepository.findByAccountId(eq(accountId), any(Pageable.class))).thenReturn(page);

        Page<Transaction> result = transactionService.getTransactions(accountId, PageRequest.of(0, 20));

        assertThat(result.getContent()).hasSize(1);
        assertThat(result.getContent().get(0).getAccountId()).isEqualTo(accountId);
        verify(transactionRepository).findByAccountId(eq(accountId), any(Pageable.class));
        verify(transactionRepository, never()).findAll(any(Pageable.class));
    }

    @Test
    void getTransactions_withAccountId_noTransactions_shouldReturnEmptyPage() {
        when(transactionRepository.findByAccountId(eq(accountId), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of()));

        Page<Transaction> result = transactionService.getTransactions(accountId, PageRequest.of(0, 20));

        assertThat(result.getContent()).isEmpty();
        assertThat(result.getTotalElements()).isEqualTo(0);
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