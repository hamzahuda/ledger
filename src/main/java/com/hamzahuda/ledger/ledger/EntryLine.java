package com.hamzahuda.ledger.ledger;

import com.hamzahuda.ledger.account.Direction;

import java.util.UUID;

/** One planned debit or credit, before it is saved as a LedgerEntry. */
public record EntryLine(UUID accountId, Direction direction, long amountMinor) {
}
