package com.hamzahuda.ledger.account;

import java.time.Instant;
import java.util.UUID;

public record AccountResponse(UUID id, long balanceMinor, Instant createdAt) {

    public static AccountResponse from(Account account) {
        return new AccountResponse(account.getId(), account.getBalanceMinor(), account.getCreatedAt());
    }
}