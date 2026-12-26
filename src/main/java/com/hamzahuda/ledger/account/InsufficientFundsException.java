package com.hamzahuda.ledger.account;

import java.util.UUID;

public class InsufficientFundsException extends RuntimeException {

    private final UUID accountId;

    public InsufficientFundsException(UUID accountId) {
        super("Account " + accountId + " has insufficient funds");
        this.accountId = accountId;
    }

    public UUID getAccountId() {
        return accountId;
    }
}
