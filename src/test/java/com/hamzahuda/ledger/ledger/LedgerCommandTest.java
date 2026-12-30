package com.hamzahuda.ledger.ledger;

import com.hamzahuda.ledger.account.Direction;
import com.hamzahuda.ledger.ledger.LedgerCommand.Deposit;
import com.hamzahuda.ledger.ledger.LedgerCommand.Transfer;
import com.hamzahuda.ledger.ledger.LedgerCommand.Withdrawal;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.api.Assertions.assertAll;

class LedgerCommandTest {

    private final UUID cash = UUID.randomUUID();
    private final UUID wallet = UUID.randomUUID();
    private final UUID otherWallet = UUID.randomUUID();

    @Test
    void depositDebitsPlatformCashAndCreditsTheWallet() {
        var deposit = new Deposit(wallet, 2_500, "Top up");

        assertThat(deposit.lines(cash)).containsExactly(
                new EntryLine(cash, Direction.DEBIT, 2_500),
                new EntryLine(wallet, Direction.CREDIT, 2_500));
    }

    @Test
    void withdrawalDebitsTheWalletAndCreditsPlatformCash() {
        var withdrawal = new Withdrawal(wallet, 2_500, "Cash out");

        assertThat(withdrawal.lines(cash)).containsExactly(
                new EntryLine(wallet, Direction.DEBIT, 2_500),
                new EntryLine(cash, Direction.CREDIT, 2_500));
    }

    @Test
    void transferDebitsTheSenderAndCreditsTheRecipient() {
        var transfer = new Transfer(wallet, otherWallet, 2_500, "Rent");

        assertThat(transfer.lines(cash)).containsExactly(
                new EntryLine(wallet, Direction.DEBIT, 2_500),
                new EntryLine(otherWallet, Direction.CREDIT, 2_500));
    }

    // --- type and ownership ---

    @Test
    void ownedAccountIsTheOneTheUserMustControl() {
        assertThat(new Deposit(wallet, 1, null).ownedAccountId()).isEqualTo(wallet);
        assertThat(new Withdrawal(wallet, 1, null).ownedAccountId()).isEqualTo(wallet);
        assertThat(new Transfer(wallet, otherWallet, 1, null).ownedAccountId()).isEqualTo(wallet);
    }

    // --- validation ---

    @ParameterizedTest
    @ValueSource(longs = {0, -1})
    void zeroOrNegativeAmountsAreRejected(long amount) {
        assertAll(
                () -> assertThatThrownBy(() -> new Deposit(wallet, amount, null))
                        .isInstanceOf(InvalidTransactionException.class),
                () -> assertThatThrownBy(() -> new Withdrawal(wallet, amount, null))
                        .isInstanceOf(InvalidTransactionException.class),
                () -> assertThatThrownBy(() -> new Transfer(wallet, otherWallet, amount, null))
                        .isInstanceOf(InvalidTransactionException.class)
        );
    }


    @Test
    void transferToTheSameAccountIsRejected() {
        // a separate but equal UUID, so comparing with == would fail this test
        UUID sameWallet = UUID.fromString(wallet.toString());

        assertThatThrownBy(() -> new Transfer(wallet, sameWallet, 100, null))
                .isInstanceOf(InvalidTransactionException.class)
                .hasMessageContaining("same account");
    }
}