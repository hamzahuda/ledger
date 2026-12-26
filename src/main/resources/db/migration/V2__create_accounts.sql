--   CUSTOMER accounts are user wallets: credit-normal (the platform owes the user this money),
--            always have an owner, and can never go negative.
--   SYSTEM accounts belong to the platform (e.g. PLATFORM_CASH): no owner, identified by
--            system_code, and allowed to go negative.

CREATE TABLE accounts (
    id            UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    owner_id      UUID        REFERENCES users (id),   -- NULL for system accounts
    type          TEXT        NOT NULL,                -- 'CUSTOMER' or 'SYSTEM'
    system_code   TEXT,                                -- e.g. 'PLATFORM_CASH'; NULL for customers
    normality     TEXT        NOT NULL,                -- 'DEBIT' or 'CREDIT'
    balance_minor BIGINT      NOT NULL DEFAULT 0,      -- cached balance in pence
    created_at    TIMESTAMPTZ NOT NULL DEFAULT now(),

    CONSTRAINT accounts_type_valid         CHECK (type IN ('CUSTOMER', 'SYSTEM')),
    CONSTRAINT accounts_normality_valid    CHECK (normality IN ('DEBIT', 'CREDIT')),
    CONSTRAINT accounts_system_code_unique UNIQUE (system_code),

    -- customers must have an owner and no system code; system accounts the reverse
    CONSTRAINT accounts_owner_matches_type CHECK (
        (type = 'CUSTOMER' AND owner_id IS NOT NULL AND system_code IS NULL) OR
        (type = 'SYSTEM'   AND owner_id IS NULL     AND system_code IS NOT NULL)
    ),

    -- customer wallets are always credit-normal
    CONSTRAINT accounts_customer_credit_normal CHECK (type = 'SYSTEM' OR normality = 'CREDIT'),

    -- customer wallets can never be overdrawn
    CONSTRAINT accounts_customer_not_negative  CHECK (type = 'SYSTEM' OR balance_minor >= 0)
);

CREATE INDEX accounts_owner_id_idx ON accounts (owner_id);
