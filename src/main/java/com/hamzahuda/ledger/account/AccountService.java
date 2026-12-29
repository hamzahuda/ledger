package com.hamzahuda.ledger.account;

import org.springframework.stereotype.Service;

import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@Service
public class AccountService {

    private static final String PLATFORM_CASH = "PLATFORM_CASH";

    private final AccountRepository accounts;

    AccountService(AccountRepository accounts) {
        this.accounts = accounts;
    }

    public UUID platformCashId() {
        return accounts.findBySystemCode(PLATFORM_CASH)
                .map(Account::getId)
                .orElseThrow(() -> new IllegalStateException(PLATFORM_CASH + " account is missing"));
    }

    /** Loads accounts in ID order, so transactions sharing accounts won't deadlock */
    public Map<UUID, Account> loadByIds(Collection<UUID> ids) {
        Map<UUID, Account> found = new HashMap<>();
        for (Account account : accounts.findAllByIdInOrderById(ids)) {
            found.put(account.getId(), account);
        }
        for (UUID id : ids) {
            if (!found.containsKey(id)) {
                throw new AccountNotFoundException(id);
            }
        }
        return found;
    }

    public Account getOwned(UUID accountId, UUID userId) {
        return accounts.findById(accountId)
                .filter(account -> account.isOwnedBy(userId))
                .orElseThrow(() -> new AccountNotFoundException(accountId));
    }

    public Account createWallet(UUID ownerId) {
        return accounts.save(Account.customerWallet(ownerId));
    }
}