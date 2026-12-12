--Table meta data updates to add currency conversion terms--
--Here, we use the auto-named constraint by PostgreSQL--
ALTER TABLE accounts 
DROP CONSTRAINT accounts_type_check,
ADD CONSTRAINT accounts_type_check CHECK (type in ('USER', 'SYSTEM', 'FEE'));

ALTER TABLE ledger_transactions
DROP CONSTRAINT ledger_transactions_type_check,
ADD CONSTRAINT ledger_transactions_type_check CHECK (type in ('DEPOSIT', 'CONVERSION'));

--New table for storing conversion entries--
CREATE TABLE conversions (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    transaction_id BIGINT NOT NULL UNIQUE REFERENCES ledger_transactions(id),
    from_account_id BIGINT NOT NULL REFERENCES accounts(id),
    to_account_id BIGINT NOT NULL REFERENCES accounts(id),
    from_currency VARCHAR(3) NOT NULL CHECK (from_currency ~ '^[A-Z]{3}$'),
    to_currency VARCHAR(3) NOT NULL CHECK (to_currency ~ '^[A-Z]{3}$'),
    rate NUMERIC(19,8) NOT NULL CHECK (rate > 0),
    fee BIGINT NOT NULL CHECK (fee >= 0),
    source_amount BIGINT NOT NULL CHECK (source_amount > 0),
    target_amount BIGINT NOT NULL CHECK (target_amount > 0),
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT conversion_different_accounts CHECK (from_account_id <> to_account_id),
    CONSTRAINT conversion_different_currencies CHECK (from_currency <> to_currency),
    CONSTRAINT conversion_fee_below_amount CHECK (fee < source_amount)
);

--Seed accounts for remaining currencies and fee accounts--
INSERT INTO accounts(owner, currency, type) VALUES
    ('SYSTEM-USD', 'USD', 'SYSTEM'),
    ('SYSTEM-GBP', 'GBP', 'SYSTEM'),
    ('FEE-INR', 'INR', 'FEE'),
    ('FEE-USD', 'USD', 'FEE'),
    ('FEE-GBP', 'GBP', 'FEE');