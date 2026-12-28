package com.hamzahuda.ledger.ledger;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** The JSON returned after a deposit, withdrawal or transfer. */
public record TransactionResponse(
        UUID id,
        TransactionType type,
        String description,
        Instant createdAt,
        List<EntryResponse> entries
) {
    public static TransactionResponse from(LedgerTransaction transaction) {
        return new TransactionResponse(
                transaction.getId(),
                transaction.getType(),
                transaction.getDescription(),
                transaction.getCreatedAt(),
                transaction.getEntries().stream()
                        .map(EntryResponse::from)
                        .toList());
    }
}