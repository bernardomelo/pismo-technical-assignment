package com.pismo.credit.controller;

import com.pismo.credit.BaseIntegrationTest;
import com.pismo.credit.repository.AccountRepository;
import com.pismo.credit.repository.TransactionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.*;

import org.springframework.core.ParameterizedTypeReference;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;

class TransactionControllerE2ETest extends BaseIntegrationTest {

    @Autowired
    private TestRestTemplate restTemplate;

    @Autowired
    private AccountRepository accountRepository;

    @Autowired
    private TransactionRepository transactionRepository;

    private String accountId;

    @BeforeEach
    void setUp() {
        transactionRepository.deleteAll();
        accountRepository.deleteAll();

        String body = "{\"document_number\": \"12345678900\"}";
        ResponseEntity<Map<String, Object>> response = restTemplate.exchange(
                "/accounts", HttpMethod.POST, httpEntity(body),
                new ParameterizedTypeReference<Map<String, Object>>() {});
        accountId = (String) response.getBody().get("account_id");
    }

    @Test
    void processTransaction_compraAVista_shouldReturn201_withNegativeAmount() {
        String body = String.format(
                "{\"account_id\": \"%s\", \"operation_type_id\": 1, \"amount\": 50.00}", accountId);

        ResponseEntity<String> response = restTemplate.postForEntity(
                "/transactions", httpEntity(body), String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(response.getBody()).contains("-50");
    }

    @Test
    void processTransaction_compraParcelada_shouldReturn201_withNegativeAmount() {
        String body = String.format(
                "{\"account_id\": \"%s\", \"operation_type_id\": 2, \"amount\": 100.00}", accountId);

        ResponseEntity<String> response = restTemplate.postForEntity(
                "/transactions", httpEntity(body), String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(response.getBody()).contains("-100");
    }

    @Test
    void processTransaction_saque_shouldReturn201_withNegativeAmount() {
        String body = String.format(
                "{\"account_id\": \"%s\", \"operation_type_id\": 3, \"amount\": 75.00}", accountId);

        ResponseEntity<String> response = restTemplate.postForEntity(
                "/transactions", httpEntity(body), String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(response.getBody()).contains("-75");
    }

    @Test
    void processTransaction_pagamento_shouldReturn201_withPositiveAmount() {
        String body = String.format(
                "{\"account_id\": \"%s\", \"operation_type_id\": 4, \"amount\": 200.00}", accountId);

        ResponseEntity<String> response = restTemplate.postForEntity(
                "/transactions", httpEntity(body), String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(response.getBody()).contains("200");
        assertThat(response.getBody()).doesNotContain("-200");
    }

    @Test
    void processTransaction_shouldReturn404_whenAccountNotFound() {
        String body = String.format(
                "{\"account_id\": \"%s\", \"operation_type_id\": 1, \"amount\": 50.00}",
                UUID.randomUUID());

        ResponseEntity<String> response = restTemplate.postForEntity(
                "/transactions", httpEntity(body), String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    void processTransaction_shouldReturn404_whenOperationTypeNotFound() {
        String body = String.format(
                "{\"account_id\": \"%s\", \"operation_type_id\": 99, \"amount\": 50.00}", accountId);

        ResponseEntity<String> response = restTemplate.postForEntity(
                "/transactions", httpEntity(body), String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    void processTransaction_shouldReturn400_whenAmountIsNegative() {
        String body = String.format(
                "{\"account_id\": \"%s\", \"operation_type_id\": 1, \"amount\": -50.00}", accountId);

        ResponseEntity<String> response = restTemplate.postForEntity(
                "/transactions", httpEntity(body), String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void processTransaction_shouldReturn400_whenFieldsMissing() {
        String body = "{}";

        ResponseEntity<String> response = restTemplate.postForEntity(
                "/transactions", httpEntity(body), String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    @SuppressWarnings("unchecked")
    void getAllTransactions_shouldReturn200_withPageStructure() {
        String body = String.format(
                "{\"account_id\": \"%s\", \"operation_type_id\": 1, \"amount\": 50.00}", accountId);
        restTemplate.postForEntity("/transactions", httpEntity(body), String.class);

        ResponseEntity<Map<String, Object>> response = restTemplate.exchange(
                "/transactions", HttpMethod.GET, httpEntity(null),
                new ParameterizedTypeReference<Map<String, Object>>() {});

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);

        Map<String, Object> page = response.getBody();
        assertThat(page.get("total_elements")).isEqualTo(1);
        assertThat(page.get("total_pages")).isEqualTo(1);

        List<Map<String, Object>> content = (List<Map<String, Object>>) page.get("content");
        assertThat(content).hasSize(1);

        Map<String, Object> transaction = content.get(0);
        assertThat(transaction.get("account_id")).isEqualTo(accountId);
        assertThat(transaction.get("operation_type_id")).isEqualTo(1);
        assertThat(transaction.get("amount")).isEqualTo(-50.0);
    }

    @Test
    @SuppressWarnings("unchecked")
    void getAllTransactions_withAccountId_shouldReturnOnlyMatchingTransactions() {
        String body = String.format(
                "{\"account_id\": \"%s\", \"operation_type_id\": 1, \"amount\": 50.00}", accountId);
        restTemplate.postForEntity("/transactions", httpEntity(body), String.class);

        ResponseEntity<Map<String, Object>> response = restTemplate.exchange(
                "/transactions?accountId=" + accountId, HttpMethod.GET, httpEntity(null),
                new ParameterizedTypeReference<Map<String, Object>>() {});

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);

        Map<String, Object> page = response.getBody();
        assertThat(page.get("total_elements")).isEqualTo(1);

        List<Map<String, Object>> content = (List<Map<String, Object>>) page.get("content");
        assertThat(content).hasSize(1);
        assertThat(content.get(0).get("account_id")).isEqualTo(accountId);
    }

    @Test
    @SuppressWarnings("unchecked")
    void getAllTransactions_withUnknownAccountId_shouldReturnEmptyPage() {
        ResponseEntity<Map<String, Object>> response = restTemplate.exchange(
                "/transactions?accountId=" + UUID.randomUUID(), HttpMethod.GET, httpEntity(null),
                new ParameterizedTypeReference<Map<String, Object>>() {});

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        Map<String, Object> page = response.getBody();
        assertThat(page.get("total_elements")).isEqualTo(0);
    }

    @Test
    void health_shouldReturn200_withoutAuthentication() {
        ResponseEntity<String> response = restTemplate.exchange(
                "/actuator/health", HttpMethod.GET,
                new HttpEntity<>(new HttpHeaders()), String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).contains("UP");
    }

    private HttpEntity<String> httpEntity(String body) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.set("X-API-Key", "test-api-key");
        return new HttpEntity<>(body, headers);
    }
}