package com.pismo.credit.dto;

import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import com.pismo.credit.entity.Account;
import lombok.Data;

import java.util.UUID;

@Data
@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
public class AccountResponse {

    private UUID accountId;
    private String documentNumber;

    public static AccountResponse from(Account account) {
        AccountResponse response = new AccountResponse();
        response.accountId = account.getId();
        response.documentNumber = account.getDocumentNumber();
        return response;
    }
}