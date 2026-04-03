CREATE TABLE operation_types (
    id SERIAL PRIMARY KEY,
    description VARCHAR(50) NOT NULL,
    is_debit BOOLEAN NOT NULL
);

INSERT INTO operation_types (id, description, is_debit) VALUES
    (1, 'COMPRA A VISTA', true),
    (2, 'COMPRA PARCELADA', true),
    (3, 'SAQUE', true),
    (4, 'PAGAMENTO', false);