package com.hamzahuda.ledger.ledger;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.util.UUID;

public final class TransactionRequests {

    private TransactionRequests() {
    }

    public record DepositRequest(
            @NotNull UUID accountId,
            @Positive long amountMinor,
            String description) {
    }

    public record WithdrawalRequest(
            @NotNull UUID accountId,
            @Positive long amountMinor,
            String description) {
    }

    public record TransferRequest(
            @NotNull UUID fromAccountId,
            @NotNull UUID toAccountId,
            @Positive long amountMinor,
            String description) {
    }
}