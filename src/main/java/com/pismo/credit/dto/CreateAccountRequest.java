package com.pismo.credit.dto;

import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

@Data
@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
public class CreateAccountRequest {

    @NotBlank(message = "document_number is required")
    @Pattern(regexp = "\\d{6,}", message = "document_number must be at least 6 digits")
    private String documentNumber;
}