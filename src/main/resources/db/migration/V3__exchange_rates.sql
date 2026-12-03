--Table for exchange rates--
CREATE TABLE exchange_rates (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    base_currency VARCHAR(3) NOT NULL CHECK (base_currency ~ '^[A-Z]{3}$'),
    quote_currency VARCHAR(3) NOT NULL CHECK (quote_currency ~ '^[A-Z]{3}$'),
    rate NUMERIC(19,8) NOT NULL CHECK (rate>0),
    fee BIGINT NOT NULL CHECK (fee>=0),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT different_currencies CHECK (base_currency <> quote_currency),
    CONSTRAINT unique_currency_pair UNIQUE (base_currency, quote_currency)
);

--Base entries--
INSERT INTO exchange_rates (base_currency, quote_currency, rate, fee) VALUES
    ('USD', 'INR', 88.00000000,  200),    -- $1 = ₹88.00,   fee $2.00
    ('INR', 'USD',  0.01130000, 10000),   -- ₹1 = $0.0113,  fee ₹100.00
    ('GBP', 'INR', 118.00000000, 200),    -- £1 = ₹118.00,  fee £2.00
    ('INR', 'GBP',  0.00845000, 10000);   -- ₹1 = £0.00845, fee ₹100.00