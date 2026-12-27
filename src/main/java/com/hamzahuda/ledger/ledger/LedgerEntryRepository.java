package com.hamzahuda.ledger.ledger;

import org.springframework.data.repository.Repository;

import java.util.UUID;

interface LedgerEntryRepository extends Repository<LedgerEntry, UUID> {
}
