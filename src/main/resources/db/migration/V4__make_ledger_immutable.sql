-- Ledger tables are append-only: block UPDATE, DELETE and TRUNCATE.

CREATE FUNCTION prevent_ledger_changes() RETURNS trigger
    LANGUAGE plpgsql AS $$
BEGIN
    RAISE EXCEPTION '% on % is not allowed: the ledger is append-only', TG_OP, TG_TABLE_NAME;
END;
$$;

CREATE TRIGGER ledger_entries_immutable
    BEFORE UPDATE OR DELETE ON ledger_entries
    FOR EACH ROW EXECUTE FUNCTION prevent_ledger_changes();

CREATE TRIGGER ledger_transactions_immutable
    BEFORE UPDATE OR DELETE ON ledger_transactions
    FOR EACH ROW EXECUTE FUNCTION prevent_ledger_changes();

CREATE TRIGGER ledger_entries_no_truncate
    BEFORE TRUNCATE ON ledger_entries
    FOR EACH STATEMENT EXECUTE FUNCTION prevent_ledger_changes();

CREATE TRIGGER ledger_transactions_no_truncate
    BEFORE TRUNCATE ON ledger_transactions
    FOR EACH STATEMENT EXECUTE FUNCTION prevent_ledger_changes();

CREATE FUNCTION prevent_late_ledger_entries() RETURNS trigger
    LANGUAGE plpgsql AS $$
BEGIN
    IF EXISTS (
        SELECT 1
        FROM ledger_transactions
        WHERE id = NEW.transaction_id
          AND created_xid != pg_current_xact_id()
    ) THEN
        RAISE EXCEPTION 'Ledger transaction % is sealed: entries cannot be added after commit',
            NEW.transaction_id;
    END IF;

    RETURN NEW;
END;
$$;

CREATE TRIGGER ledger_entries_sealed
    BEFORE INSERT ON ledger_entries
    FOR EACH ROW EXECUTE FUNCTION prevent_late_ledger_entries();