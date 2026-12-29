package com.hamzahuda.ledger.ledger;

import org.springframework.data.repository.Repository;

import java.util.UUID;

interface LedgerTransactionRepository extends Repository<LedgerTransaction, UUID> {
    LedgerTransaction save(LedgerTransaction transaction);
}
