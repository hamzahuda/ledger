package com.hamzahuda.ledger.ledger;

import com.hamzahuda.ledger.account.Account;
import com.hamzahuda.ledger.account.AccountNotFoundException;
import com.hamzahuda.ledger.account.AccountService;
import com.hamzahuda.ledger.account.InsufficientFundsException;
import com.hamzahuda.ledger.ledger.LedgerCommand.Transfer;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class LedgerService {

    private final AccountService accountService;
    private final LedgerTransactionRepository transactions;
    private final LedgerEntryRepository entries;

    LedgerService(AccountService accountService, LedgerTransactionRepository transactions, LedgerEntryRepository entries) {
        this.accountService = accountService;
        this.transactions = transactions;
        this.entries = entries;
    }

    /**
     * Applies the command in full, or changes nothing if it throws.
     * @throws AccountNotFoundException if an account doesn't exist or the user may not use it
     * @throws InsufficientFundsException if a wallet would go below zero
     */
    @Transactional
    public LedgerTransaction post(LedgerCommand command, UUID initiatedBy) {
        List<EntryLine> lines = command.lines(accountService.platformCashId());
        Map<UUID, Account> accounts = accountService.loadByIds(
                lines.stream().map(EntryLine::accountId).toList());

        requireOwner(accounts.get(command.ownedAccountId()), initiatedBy);
        if (command instanceof Transfer transfer) {
            requireCustomerAccount(accounts.get(transfer.toAccountId()));
        }

        var transaction = new LedgerTransaction(command.type(), command.description(), initiatedBy);
        for (EntryLine line : lines) {
            accounts.get(line.accountId()).apply(line.direction(), line.amountMinor());
            transaction.addEntry(line.accountId(), line.direction(), line.amountMinor());
        }
        return transactions.save(transaction);
    }

    /**
     * An account's entries, newest first.
     * @throws AccountNotFoundException if the account doesn't exist or belongs to someone else
     */
    @Transactional(readOnly = true)
    public Page<LedgerEntry> entryHistory(UUID accountId, UUID userId, int page, int size) {
        accountService.getOwned(accountId, userId);
        return entries.findByAccountIdOrderByCreatedAtDescIdAsc(accountId, PageRequest.of(page, size));
    }

    private static void requireOwner(Account account, UUID userId) {
        if (!account.isOwnedBy(userId)) {
            throw new AccountNotFoundException(account.getId());
        }
    }

    /** Stops users transferring money into the platform's accounts. */
    private static void requireCustomerAccount(Account account) {
        if (!account.isCustomer()) {
            throw new AccountNotFoundException(account.getId());
        }
    }
}