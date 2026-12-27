package com.hamzahuda.ledger;

import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.api.Assertions.assertAll;

/**
 * Checks the rules enforced by the database, using plain SQL to bypass the entities.
 * Not @Transactional: some rules only take effect at, or after, a real commit.
 * Ledger rows can't be deleted, so every test creates its own uniquely named data.
 */
@Import(TestcontainersConfiguration.class)
@SpringBootTest
class DatabaseConstraintsTest {

    @Autowired
    JdbcTemplate jdbc;

    @Autowired
    TransactionTemplate tx;

    UUID user;
    UUID wallet;
    UUID cash;
    UUID deposit;

    @BeforeEach
    void commitAValidDeposit() {
        user = insertUser(uniqueEmail(), "USER");
        wallet = insertAccount(user, "CUSTOMER", null, "CREDIT", 0);
        cash = insertAccount(null, "SYSTEM", "CASH_" + UUID.randomUUID(), "DEBIT", 0);
        deposit = post("DEPOSIT", null, debit(cash, 100), credit(wallet, 100));
    }

    // --- users ---

    @Test
    void invalidUsersAreRejected() {
        String email = uniqueEmail();
        insertUser(email, "USER");

        assertAll(
                () -> assertRejected("users_email_unique", () -> insertUser(email, "USER")),
                () -> assertRejected("users_email_normalised", () -> insertUser("A" + uniqueEmail(), "USER")),
                () -> assertRejected("users_email_normalised", () -> insertUser(" " + uniqueEmail(), "USER")),
                () -> assertRejected("users_role_valid", () -> insertUser(uniqueEmail(), "ROOT")),

                // CHECK constraints let NULL through, so NOT NULL has to catch this
                () -> assertRejected("null value in column \"role\"", () -> insertUser(uniqueEmail(), null))
        );
    }

    // --- accounts ---

    @Test
    void invalidAccountsAreRejected() {
        String code = "CODE_" + UUID.randomUUID();
        insertAccount(null, "SYSTEM", code, "DEBIT", 0);

        assertAll(
                // breaks two constraints and Postgres only names one, so accept either
                () -> assertRejected("violates check constraint",
                        () -> insertAccount(user, "OTHER", null, "CREDIT", 0)),

                () -> assertRejected("accounts_normality_valid",
                        () -> insertAccount(null, "SYSTEM", "X", "OTHER", 0)),
                () -> assertRejected("accounts_customer_credit_normal",
                        () -> insertAccount(user, "CUSTOMER", null, "DEBIT", 0)),
                () -> assertRejected("accounts_system_code_unique",
                        () -> insertAccount(null, "SYSTEM", code, "DEBIT", 0)),
                () -> assertRejected("accounts_owner_id_fkey",
                        () -> insertAccount(UUID.randomUUID(), "CUSTOMER", null, "CREDIT", 0)),

                // CHECK constraints let NULL through, so NOT NULL has to catch these
                () -> assertRejected("null value in column \"type\"",
                        () -> insertAccount(user, null, null, "CREDIT", 0)),
                () -> assertRejected("null value in column \"normality\"",
                        () -> insertAccount(null, "SYSTEM", "X", null, 0))
        );
    }

    @Test
    void accountOwnershipMustMatchItsType() {
        String rule = "accounts_owner_matches_type";

        assertRejected(rule, () -> insertAccount(null, "CUSTOMER", null, "CREDIT", 0));
        assertRejected(rule, () -> insertAccount(user, "CUSTOMER", "X", "CREDIT", 0));
        assertRejected(rule, () -> insertAccount(user, "SYSTEM", "X", "DEBIT", 0));
        assertRejected(rule, () -> insertAccount(null, "SYSTEM", null, "DEBIT", 0));
    }

    @Test
    void onlySystemAccountsCanGoNegative() {
        assertRejected("accounts_customer_not_negative", () -> setBalance(wallet, -1));

        setBalance(cash, -1);
        assertThat(balanceOf(cash)).isEqualTo(-1);
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "id = gen_random_uuid()",
            "owner_id = NULL",
            "type = 'SYSTEM'",
            "system_code = 'X'",
            "normality = 'DEBIT'",
            "created_at = created_at - interval '1 day'"
    })
    void accountIdentityCannotChange(String change) {
        assertRejected("only its balance may be updated",
                () -> jdbc.update("UPDATE accounts SET " + change + " WHERE id = ?", wallet));
    }

    // --- ledger rows ---

    @Test
    void invalidTransactionsAreRejected() {
        UUID id = UUID.randomUUID();

        assertAll(
                () -> assertRejected("ledger_transactions_type_valid", () -> post("OTHER", null)),
                () -> assertRejected("ledger_transactions_reversal_link", () -> post("REVERSAL", null)),
                () -> assertRejected("ledger_transactions_reversal_link", () -> post("TRANSFER", deposit)),
                () -> assertRejected("ledger_transactions_reverses_id_fkey",
                        () -> post("REVERSAL", UUID.randomUUID())),
                () -> assertRejected("ledger_transactions_not_self_reversal", () -> jdbc.update(
                        "INSERT INTO ledger_transactions (id, type, reverses_id) VALUES (?, 'REVERSAL', ?)", id, id)),
                () -> assertRejected("ledger_transactions_initiated_by_fkey", () -> jdbc.update(
                        "INSERT INTO ledger_transactions (type, initiated_by) VALUES ('DEPOSIT', ?)",
                        UUID.randomUUID())),

                // CHECK constraints let NULL through, so NOT NULL has to catch this
                () -> assertRejected("null value in column \"type\"", () -> post(null, null))
        );
    }

    @Test
    void invalidEntriesAreRejected() {
        assertAll(
                () -> assertRejected("ledger_entries_direction_valid",
                        () -> post("DEPOSIT", null, new Entry(wallet, "OTHER", 100L))),
                () -> assertRejected("ledger_entries_amount_positive",
                        () -> post("DEPOSIT", null, credit(wallet, 0))),
                () -> assertRejected("ledger_entries_amount_positive",
                        () -> post("DEPOSIT", null, credit(wallet, -1))),
                () -> assertRejected("ledger_entries_account_id_fkey",
                        () -> post("DEPOSIT", null, credit(UUID.randomUUID(), 100))),
                () -> assertRejected("ledger_entries_transaction_id_fkey",
                        () -> insertEntry(UUID.randomUUID(), credit(wallet, 100))),

                // CHECK constraints let NULL through, so NOT NULL has to catch these
                () -> assertRejected("null value in column \"direction\"",
                        () -> post("DEPOSIT", null, new Entry(wallet, null, 100L))),
                () -> assertRejected("null value in column \"amount_minor\"",
                        () -> post("DEPOSIT", null, new Entry(wallet, "CREDIT", null)))
        );
    }

    // --- double entry ---

    @Test
    void unbalancedTransactionsCannotCommit() {
        assertRejected("is unbalanced", () -> post("DEPOSIT", null));
        assertRejected("is unbalanced", () -> post("DEPOSIT", null, debit(cash, 100), credit(wallet, 99)));
    }

    // --- reversals ---

    @Test
    void reversalMustExactlyCancelTheOriginal() {
        UUID otherWallet = insertAccount(user, "CUSTOMER", null, "CREDIT", 0);

        assertRejected("does not cancel out",
                () -> post("REVERSAL", deposit, debit(wallet, 50), credit(cash, 50)));
        assertRejected("does not cancel out",
                () -> post("REVERSAL", deposit, debit(otherWallet, 100), credit(cash, 100)));
        assertRejected("does not cancel out",
                () -> post("REVERSAL", deposit, debit(cash, 100), credit(wallet, 100)));
    }

    @Test
    void transactionCanOnlyBeReversedOnce() {
        post("REVERSAL", deposit, debit(wallet, 100), credit(cash, 100));

        assertRejected("ledger_transactions_reversed_once",
                () -> post("REVERSAL", deposit, debit(wallet, 100), credit(cash, 100)));
    }

    // --- append-only ---

    @ParameterizedTest
    @CsvSource({
            "UPDATE,   ledger_entries,      UPDATE ledger_entries SET amount_minor = 1",
            "DELETE,   ledger_entries,      DELETE FROM ledger_entries",
            "TRUNCATE, ledger_entries,      TRUNCATE ledger_entries",
            "UPDATE,   ledger_transactions, UPDATE ledger_transactions SET description = 'edited'",
            "DELETE,   ledger_transactions, DELETE FROM ledger_transactions",
            // without CASCADE the foreign key error would block this first, and the trigger wouldn't be tested
            "TRUNCATE, ledger_transactions, TRUNCATE ledger_transactions CASCADE"
    })
    void ledgerIsAppendOnly(String operation, String table, String sql) {
        assertRejected(operation + " on " + table + " is not allowed", () -> jdbc.execute(sql));
    }

    @Test
    void entriesCannotBeAddedAfterCommit() {
        assertRejected("is sealed", () -> tx.executeWithoutResult(status -> {
            insertEntry(deposit, debit(cash, 100));
            insertEntry(deposit, credit(wallet, 100));
        }));
    }

    // --- helpers ---

    private record Entry(UUID accountId, String direction, Long amountMinor) {
    }

    private static Entry debit(UUID accountId, long amountMinor) {
        return new Entry(accountId, "DEBIT", amountMinor);
    }

    private static Entry credit(UUID accountId, long amountMinor) {
        return new Entry(accountId, "CREDIT", amountMinor);
    }

    /** Inserts a transaction with its entries, then commits, which runs the deferred checks. */
    private UUID post(String type, UUID reversesId, Entry... entries) {
        return tx.execute(status -> {
            UUID id = jdbc.queryForObject(
                    "INSERT INTO ledger_transactions (type, reverses_id) VALUES (?, ?) RETURNING id",
                    UUID.class, type, reversesId);
            for (Entry entry : entries) {
                insertEntry(id, entry);
            }
            return id;
        });
    }

    private void insertEntry(UUID transactionId, Entry entry) {
        jdbc.update("""
                INSERT INTO ledger_entries (transaction_id, account_id, direction, amount_minor)
                VALUES (?, ?, ?, ?)
                """, transactionId, entry.accountId(), entry.direction(), entry.amountMinor());
    }

    private UUID insertUser(String email, String role) {
        return jdbc.queryForObject(
                "INSERT INTO users (email, password_hash, role) VALUES (?, 'hash', ?) RETURNING id",
                UUID.class, email, role);
    }

    private UUID insertAccount(UUID ownerId, String type, String systemCode, String normality, long balance) {
        return jdbc.queryForObject("""
                INSERT INTO accounts (owner_id, type, system_code, normality, balance_minor)
                VALUES (?, ?, ?, ?, ?) RETURNING id
                """, UUID.class, ownerId, type, systemCode, normality, balance);
    }

    private void setBalance(UUID accountId, long balance) {
        jdbc.update("UPDATE accounts SET balance_minor = ? WHERE id = ?", balance, accountId);
    }

    private Long balanceOf(UUID accountId) {
        return jdbc.queryForObject("SELECT balance_minor FROM accounts WHERE id = ?", Long.class, accountId);
    }

    private static String uniqueEmail() { return UUID.randomUUID() + "@example.com"; }

    /** Checks the reason too, so a test can't pass because of an unrelated failure. */
    private static void assertRejected(String reason, ThrowingCallable action) {
        assertThatThrownBy(action).rootCause().hasMessageContaining(reason);
    }
}