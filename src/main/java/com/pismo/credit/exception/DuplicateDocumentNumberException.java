package com.pismo.credit.exception;

public class DuplicateDocumentNumberException extends RuntimeException {

    public DuplicateDocumentNumberException(String documentNumber) {
        super("Account already exists with document number: " + documentNumber);
    }
}
