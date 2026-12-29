--Table meta data updates to add transfer terms--
ALTER TABLE accounts 
DROP CONSTRAINT accounts_type_check,
ADD CONSTRAINT accounts_type_check CHECK (type in ('USER', 'SYSTEM', 'FEE', 'HOLD'));

ALTER TABLE ledger_transactions
DROP CONSTRAINT ledger_transactions_type_check,
ADD CONSTRAINT ledger_transactions_type_check CHECK (type in ('DEPOSIT', 'CONVERSION', 'TRANSFER'));

--Seed accounts for HOLD during transfers--
INSERT INTO accounts(owner, currency, type) VALUES
    ('HOLD-INR', 'INR', 'HOLD'),
    ('HOLD-USD', 'USD', 'HOLD'),
    ('HOLD-GBP', 'GBP', 'HOLD');

--New transfers table--
CREATE TABLE transfers(
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    from_account_id BIGINT NOT NULL REFERENCES accounts(id),
    to_account_id BIGINT NOT NULL REFERENCES accounts(id),
    currency VARCHAR(3) NOT NULL CHECK (currency ~ '^[A-Z]{3}$'),
    amount BIGINT NOT NULL CHECK (amount > 0),
    status VARCHAR NOT NULL CHECK (status in ('PENDING', 'COMPLETED', 'FAILED', 'REVERSED')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT transfer_different_accounts CHECK (from_account_id <> to_account_id)
);

--New events table for transfer operations, one row per status change--
CREATE TABLE transfer_events(
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    transfer_id BIGINT NOT NULL REFERENCES transfers(id),
    transaction_id BIGINT NOT NULL UNIQUE REFERENCES ledger_transactions(id),
    from_status VARCHAR CHECK (from_status in ('PENDING', 'COMPLETED', 'FAILED', 'REVERSED')),
    to_status VARCHAR NOT NULL CHECK (to_status in ('PENDING', 'COMPLETED', 'FAILED', 'REVERSED')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT transfer_event_status_changes CHECK (from_status <> to_status)
);