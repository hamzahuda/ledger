package com.hamzahuda.ledger.ledger;

import com.hamzahuda.ledger.account.Direction;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class LedgerTransactionTest {

    private final UUID user = UUID.randomUUID();
    private final UUID wallet = UUID.randomUUID();

    // --- creation ---

    @Test
    void typeIsRequired() {
        assertThatThrownBy(() -> new LedgerTransaction(null, "No type", user))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("type");
    }

    @Test
    void reversalCannotBeCreatedWithoutAnOriginal() {
        assertThatThrownBy(() -> new LedgerTransaction(TransactionType.REVERSAL, "Refund", user))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> LedgerTransaction.reversalOf(null, "Refund", user))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("originalTransactionId");
    }

    @Test
    void reversalOfLinksToTheOriginal() {
        UUID original = UUID.randomUUID();

        var reversal = LedgerTransaction.reversalOf(original, "Refund", user);

        assertThat(reversal.getType()).isEqualTo(TransactionType.REVERSAL);
        assertThat(reversal.getReversesId()).isEqualTo(original);
        assertThat(reversal.getDescription()).isEqualTo("Refund");
        assertThat(reversal.getInitiatedBy()).isEqualTo(user);
    }

    // --- entries ---

    @Test
    void addEntryLinksTheEntryToItsTransaction() {
        var transaction = newDeposit();

        transaction.addEntry(wallet, Direction.CREDIT, 100);

        assertThat(transaction.getEntries()).singleElement().satisfies(entry -> {
            assertThat(entry.getTransaction()).isSameAs(transaction);
            assertThat(entry.getAccountId()).isEqualTo(wallet);
            assertThat(entry.getDirection()).isEqualTo(Direction.CREDIT);
            assertThat(entry.getAmountMinor()).isEqualTo(100);
        });
    }

    @ParameterizedTest
    @ValueSource(longs = {0, -1})
    void entryWithZeroOrNegativeAmountIsRejected(long amount) {
        var transaction = newDeposit();

        assertThatThrownBy(() -> transaction.addEntry(wallet, Direction.CREDIT, amount))
                .isInstanceOf(IllegalArgumentException.class);
        assertThat(transaction.getEntries()).isEmpty();
    }

    @Test
    void entriesCannotBeChangedThroughTheGetter() {
        var transaction = newDeposit();
        transaction.addEntry(wallet, Direction.CREDIT, 100);

        assertThatThrownBy(() -> transaction.getEntries().clear())
                .isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    void entriesCannotBeAddedOnceSaved() {
        var transaction = newDeposit();
        // Setting the id to simulate the transaction being saved to db
        ReflectionTestUtils.setField(transaction, "id", UUID.randomUUID());

        assertThatThrownBy(() -> transaction.addEntry(wallet, Direction.CREDIT, 100))
                .isInstanceOf(IllegalStateException.class);
        assertThat(transaction.getEntries()).isEmpty();
    }

    private LedgerTransaction newDeposit() {
        return new LedgerTransaction(TransactionType.DEPOSIT, "Top up", user);
    }
}