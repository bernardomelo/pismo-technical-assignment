CREATE TABLE transactions (
    id UUID DEFAULT gen_random_uuid() PRIMARY KEY,
    account_id UUID NOT NULL REFERENCES accounts(id),
    operation_type_id INTEGER NOT NULL REFERENCES operation_types(id),
    amount NUMERIC(19,2) NOT NULL,
    event_date TIMESTAMP NOT NULL DEFAULT now()
);

CREATE INDEX idx_transactions_account_id ON transactions(account_id);
