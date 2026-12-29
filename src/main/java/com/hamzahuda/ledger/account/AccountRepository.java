package com.hamzahuda.ledger.account;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Package-private so other features go through AccountService
 */
interface AccountRepository extends JpaRepository<Account, UUID> {
    Optional<Account> findBySystemCode(String systemCode);
    List<Account> findAllByIdInOrderById(Collection<UUID> ids);
}