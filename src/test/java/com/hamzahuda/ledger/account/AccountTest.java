package com.hamzahuda.ledger.account;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AccountTest {

    private final UUID owner = UUID.randomUUID();

    @Test
    void newWalletIsAnEmptyCreditNormalCustomerAccount() {
        Account wallet = Account.customerWallet(owner);

        assertThat(wallet.getBalanceMinor()).isZero();
        assertThat(wallet.getType()).isEqualTo(AccountType.CUSTOMER);
        assertThat(wallet.getNormality()).isEqualTo(Direction.CREDIT);
        assertThat(wallet.getOwnerId()).isEqualTo(owner);
        assertThat(wallet.getSystemCode()).isNull();
        assertThat(wallet.isCustomer()).isTrue();
        assertThat(wallet.isSystem()).isFalse();
    }

    @Test
    void walletRequiresAnOwner() {
        assertThatThrownBy(() -> Account.customerWallet(null))
                .isInstanceOf(NullPointerException.class);
    }

    @Test
    void creditIncreasesAWallet() {
        Account wallet = Account.customerWallet(owner);

        wallet.apply(Direction.CREDIT, 10_000);

        assertThat(wallet.getBalanceMinor()).isEqualTo(10_000);
    }

    @Test
    void debitDecreasesAWallet() {
        Account wallet = Account.customerWallet(owner);
        wallet.apply(Direction.CREDIT, 10_000);

        wallet.apply(Direction.DEBIT, 3_000);

        assertThat(wallet.getBalanceMinor()).isEqualTo(7_000);
    }

    @Test
    void walletCanBeSpentDownToExactlyZero() {
        Account wallet = Account.customerWallet(owner);
        wallet.apply(Direction.CREDIT, 5_000);

        wallet.apply(Direction.DEBIT, 5_000);

        assertThat(wallet.getBalanceMinor()).isZero();
    }

    @Test
    void overdraftIsRejectedAndBalanceIsUnchanged() {
        Account wallet = Account.customerWallet(owner);
        wallet.apply(Direction.CREDIT, 5_000);

        assertThatThrownBy(() -> wallet.apply(Direction.DEBIT, 5_001))
                .isInstanceOf(InsufficientFundsException.class);
        assertThat(wallet.getBalanceMinor()).isEqualTo(5_000);
    }

    @Test
    void debitOnAnEmptyWalletIsRejected() {
        Account wallet = Account.customerWallet(owner);

        assertThatThrownBy(() -> wallet.apply(Direction.DEBIT, 1))
                .isInstanceOf(InsufficientFundsException.class);
        assertThat(wallet.getBalanceMinor()).isZero();
    }

    @ParameterizedTest
    @ValueSource(longs = {0, -1, -10_000})
    void zeroOrNegativeAmountsAreRejected(long amount) {
        Account wallet = Account.customerWallet(owner);

        assertThatThrownBy(() -> wallet.apply(Direction.CREDIT, amount))
                .isInstanceOf(IllegalArgumentException.class);
        assertThat(wallet.getBalanceMinor()).isZero();
    }

    @Test
    void nullDirectionIsRejected() {
        Account wallet = Account.customerWallet(owner);

        assertThatThrownBy(() -> wallet.apply(null, 100))
                .isInstanceOf(NullPointerException.class);
    }

    @Test
    void overflowThrowsInsteadOfWrappingAround() {
        Account wallet = Account.customerWallet(owner);
        wallet.apply(Direction.CREDIT, Long.MAX_VALUE);

        assertThatThrownBy(() -> wallet.apply(Direction.CREDIT, 1))
                .isInstanceOf(ArithmeticException.class);
        assertThat(wallet.getBalanceMinor()).isEqualTo(Long.MAX_VALUE);
    }

    @Test
    void isOwnedByMatchesOnlyTheOwner() {
        Account wallet = Account.customerWallet(owner);

        assertThat(wallet.isOwnedBy(owner)).isTrue();
        assertThat(wallet.isOwnedBy(UUID.randomUUID())).isFalse();
        assertThat(wallet.isOwnedBy(null)).isFalse();
    }
}
