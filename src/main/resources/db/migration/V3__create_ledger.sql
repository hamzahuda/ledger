-- A ledger transaction groups two or more entries that move money.
-- Entries are the immutable record of every movement (the audit trail).

CREATE TABLE ledger_transactions (
    id           UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    type         TEXT        NOT NULL,
    description  TEXT,
    initiated_by UUID        REFERENCES users (id),                -- NULL if started by the system
    reverses_id  UUID        REFERENCES ledger_transactions (id),  -- set only on reversals
    created_at   TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_xid  XID8        NOT NULL DEFAULT pg_current_xact_id(),

    CONSTRAINT ledger_transactions_type_valid
        CHECK (type IN ('DEPOSIT', 'WITHDRAWAL', 'TRANSFER', 'REVERSAL')),

    -- a reversal must point at the transaction it reverses, and nothing else may
    CONSTRAINT ledger_transactions_reversal_link
        CHECK ((type = 'REVERSAL') = (reverses_id IS NOT NULL)),

    -- a transaction can't reverse itself
    CONSTRAINT ledger_transactions_not_self_reversal CHECK (reverses_id <> id),

    -- a transaction can be reversed at most once
    CONSTRAINT ledger_transactions_reversed_once UNIQUE (reverses_id)
);

CREATE TABLE ledger_entries (
    id             UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    transaction_id UUID        NOT NULL REFERENCES ledger_transactions (id),
    account_id     UUID        NOT NULL REFERENCES accounts (id),
    direction      TEXT        NOT NULL,
    amount_minor   BIGINT      NOT NULL,
    created_at     TIMESTAMPTZ NOT NULL DEFAULT now(),

    CONSTRAINT ledger_entries_direction_valid  CHECK (direction IN ('DEBIT', 'CREDIT')),
    CONSTRAINT ledger_entries_amount_positive  CHECK (amount_minor > 0)
);

CREATE INDEX ledger_entries_account_created_idx ON ledger_entries (account_id, created_at DESC, id);

CREATE INDEX ledger_entries_transaction_idx ON ledger_entries (transaction_id);
