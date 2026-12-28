package com.hamzahuda.ledger.ledger;

import com.hamzahuda.ledger.account.Direction;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * A request to move money. Creating one changes nothing;
 * {@link LedgerService#post} carries it out.
 */
public sealed interface LedgerCommand {

    TransactionType type();
    String description();
    UUID ownedAccountId();
    List<EntryLine> lines(UUID platformCashId);

    record Deposit(UUID accountId, long amountMinor, String description) implements LedgerCommand {

        public Deposit {
            Objects.requireNonNull(accountId, "accountId");
            LedgerCommand.requirePositive(amountMinor);
        }

        @Override
        public TransactionType type() { return TransactionType.DEPOSIT; }

        @Override
        public UUID ownedAccountId() { return accountId; }

        @Override
        public List<EntryLine> lines(UUID platformCashId) {
            return List.of(
                    new EntryLine(platformCashId, Direction.DEBIT, amountMinor),
                    new EntryLine(accountId, Direction.CREDIT, amountMinor)
            );
        }
    }

    record Withdrawal(UUID accountId, long amountMinor, String description) implements LedgerCommand {

        public Withdrawal {
            Objects.requireNonNull(accountId, "accountId");
            LedgerCommand.requirePositive(amountMinor);
        }

        @Override
        public TransactionType type() { return TransactionType.WITHDRAWAL; }

        @Override
        public UUID ownedAccountId() { return accountId; }

        @Override
        public List<EntryLine> lines(UUID platformCashId) {
            return List.of(
                    new EntryLine(accountId, Direction.DEBIT, amountMinor),
                    new EntryLine(platformCashId, Direction.CREDIT, amountMinor)
            );
        }
    }

    record Transfer(UUID fromAccountId, UUID toAccountId, long amountMinor, String description)
            implements LedgerCommand {

        public Transfer {
            Objects.requireNonNull(fromAccountId, "fromAccountId");
            Objects.requireNonNull(toAccountId, "toAccountId");
            LedgerCommand.requirePositive(amountMinor);
            if (fromAccountId.equals(toAccountId)) {
                throw new InvalidTransactionException("Cannot transfer to the same account");
            }
        }

        @Override
        public TransactionType type() { return TransactionType.TRANSFER; }

        @Override
        public UUID ownedAccountId() { return fromAccountId; }

        @Override
        public List<EntryLine> lines(UUID platformCashId) {
            return List.of(
                    new EntryLine(fromAccountId, Direction.DEBIT, amountMinor),
                    new EntryLine(toAccountId, Direction.CREDIT, amountMinor)
            );
        }
    }

    private static void requirePositive(long amountMinor) {
        if (amountMinor <= 0) {
            throw new InvalidTransactionException("Amount must be positive");
        }
    }
}