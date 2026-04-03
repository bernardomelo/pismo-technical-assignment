package com.pismo.credit.controller;

import com.pismo.credit.BaseIntegrationTest;
import com.pismo.credit.repository.AccountRepository;
import com.pismo.credit.repository.TransactionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.*;

import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;

class AccountControllerE2ETest extends BaseIntegrationTest {

    @Autowired
    private TestRestTemplate restTemplate;

    @Autowired
    private AccountRepository accountRepository;

    @Autowired
    private TransactionRepository transactionRepository;

    @BeforeEach
    void cleanUp() {
        transactionRepository.deleteAll();
        accountRepository.deleteAll();
    }

    @Test
    void createAccount_shouldReturn201_withValidBody() {
        String body = "{\"document_number\": \"12345678900\"}";

        ResponseEntity<String> response = restTemplate.postForEntity(
                "/accounts", httpEntity(body), String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(response.getBody()).contains("document_number");
        assertThat(response.getBody()).contains("12345678900");
    }

    @Test
    void createAccount_shouldReturn400_whenDocumentNumberMissing() {
        String body = "{}";

        ResponseEntity<String> response = restTemplate.postForEntity(
                "/accounts", httpEntity(body), String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void createAccount_shouldReturn400_whenDocumentNumberInvalidFormat() {
        String body = "{\"document_number\": \"abc\"}";

        ResponseEntity<String> response = restTemplate.postForEntity(
                "/accounts", httpEntity(body), String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void createAccount_shouldReturn409_whenDocumentNumberAlreadyExists() {
        String body = "{\"document_number\": \"12345678900\"}";

        restTemplate.postForEntity("/accounts", httpEntity(body), String.class);
        ResponseEntity<String> response = restTemplate.postForEntity(
                "/accounts", httpEntity(body), String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(response.getBody()).contains("12345678900");
    }

    @Test
    void getAccount_shouldReturn200_whenExists() {
        String body = "{\"document_number\": \"12345678900\"}";
        ResponseEntity<Map<String, Object>> created = restTemplate.exchange(
                "/accounts", HttpMethod.POST, httpEntity(body),
                new ParameterizedTypeReference<Map<String, Object>>() {});

        String id = (String) created.getBody().get("account_id");

        ResponseEntity<Map<String, Object>> response = restTemplate.exchange(
                "/accounts/" + id, HttpMethod.GET, httpEntity(null),
                new ParameterizedTypeReference<Map<String, Object>>() {});

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody().get("account_id")).isEqualTo(id);
        assertThat(response.getBody().get("document_number")).isEqualTo("12345678900");
    }

    @Test
    void getAccount_shouldReturn404_whenNotExists() {
        ResponseEntity<String> response = restTemplate.exchange(
                "/accounts/" + UUID.randomUUID(),
                HttpMethod.GET, httpEntity(null), String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    void unknownPath_shouldReturn404_withJsonBody() {
        ResponseEntity<String> response = restTemplate.exchange(
                "/unknown/path", HttpMethod.GET, httpEntity(null), String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(response.getBody()).contains("status");
        assertThat(response.getBody()).contains("404");
        assertThat(response.getBody()).doesNotContain("stackTrace");
        assertThat(response.getBody()).doesNotContain("exception");
    }

    @Test
    void getAccount_shouldReturn400_whenInvalidUUID() {
        ResponseEntity<String> response = restTemplate.exchange(
                "/accounts/not-a-uuid",
                HttpMethod.GET, httpEntity(null), String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    private HttpEntity<String> httpEntity(String body) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.set("X-API-Key", "test-api-key");
        return new HttpEntity<>(body, headers);
    }
}