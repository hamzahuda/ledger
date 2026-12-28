package com.hamzahuda.ledger.ledger;

import com.hamzahuda.ledger.account.Direction;

import java.time.Instant;
import java.util.UUID;

public record EntryResponse(
        UUID id,
        UUID transactionId,
        UUID accountId,
        Direction direction,
        long amountMinor,
        Instant createdAt
) {
    public static EntryResponse from(LedgerEntry entry) {
        return new EntryResponse(
                entry.getId(),
                entry.getTransaction().getId(),
                entry.getAccountId(),
                entry.getDirection(),
                entry.getAmountMinor(),
                entry.getCreatedAt());
    }
}