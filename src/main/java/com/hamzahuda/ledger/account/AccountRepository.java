package com.hamzahuda.ledger.account;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

/**
 * Package-private so other features go through AccountService
 */
interface AccountRepository extends JpaRepository<Account, UUID> {
}