package com.pismo.credit.exception;

public class OperationTypeNotFoundException extends RuntimeException {
    public OperationTypeNotFoundException(Integer operationTypeId) {
        super("Operation type not found: " + operationTypeId);
    }
}