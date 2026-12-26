-- Every ledger transaction must have 2+ entries that net to zero, checked at commit.

CREATE FUNCTION check_transaction_balanced() RETURNS trigger
    LANGUAGE plpgsql AS $$
DECLARE
    tx_id       UUID;
    entry_count INT;
    net         BIGINT;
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

    RETURN NULL;
END;
$$;

CREATE CONSTRAINT TRIGGER ledger_transactions_balanced
    AFTER INSERT ON ledger_transactions
    DEFERRABLE INITIALLY DEFERRED
    FOR EACH ROW EXECUTE FUNCTION check_transaction_balanced();

CREATE CONSTRAINT TRIGGER ledger_entries_balanced
    AFTER INSERT ON ledger_entries
    DEFERRABLE INITIALLY DEFERRED
    FOR EACH ROW EXECUTE FUNCTION check_transaction_balanced();