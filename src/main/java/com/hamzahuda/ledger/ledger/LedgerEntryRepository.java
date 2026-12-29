package com.hamzahuda.ledger.ledger;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.repository.Repository;

import java.util.UUID;

interface LedgerEntryRepository extends Repository<LedgerEntry, UUID> {
    Page<LedgerEntry> findByAccountIdOrderByCreatedAtDescIdAsc(UUID accountId, Pageable pageable);
}