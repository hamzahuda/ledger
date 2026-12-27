-- every ledger transaction has 2+ entries that net to zero
-- a reversal exactly cancels its original on every account

CREATE FUNCTION check_ledger_transaction() RETURNS trigger
    LANGUAGE plpgsql AS $$
DECLARE
    tx_id       UUID;
    entry_count INT;
    net         NUMERIC;
    original_id UUID;
BEGIN
    IF TG_TABLE_NAME = 'ledger_transactions' THEN
        tx_id := NEW.id;
    ELSE
        tx_id := NEW.transaction_id;
    END IF;

    SELECT count(*),
           COALESCE(sum(CASE WHEN direction = 'DEBIT' THEN amount_minor ELSE -amount_minor END), 0)
    INTO entry_count, net
    FROM ledger_entries
    WHERE transaction_id = tx_id;

    IF entry_count < 2 OR net <> 0 THEN
        RAISE EXCEPTION 'Ledger transaction % is unbalanced (entries: %, net: %)',
            tx_id, entry_count, net;
    END IF;

    SELECT reverses_id INTO original_id
    FROM ledger_transactions
    WHERE id = tx_id;

    IF original_id IS NOT NULL AND EXISTS (
        SELECT 1
        FROM ledger_entries
        WHERE transaction_id IN (tx_id, original_id)
        GROUP BY account_id
        HAVING sum(CASE WHEN direction = 'DEBIT' THEN amount_minor ELSE -amount_minor END) <> 0
    ) THEN
        RAISE EXCEPTION 'Reversal % does not cancel out transaction %', tx_id, original_id;
    END IF;

    RETURN NULL;
END;
$$;

CREATE CONSTRAINT TRIGGER ledger_transactions_balanced
    AFTER INSERT ON ledger_transactions
    DEFERRABLE INITIALLY DEFERRED
    FOR EACH ROW EXECUTE FUNCTION check_ledger_transaction();

CREATE CONSTRAINT TRIGGER ledger_entries_balanced
    AFTER INSERT ON ledger_entries
    DEFERRABLE INITIALLY DEFERRED
    FOR EACH ROW EXECUTE FUNCTION check_ledger_transaction();