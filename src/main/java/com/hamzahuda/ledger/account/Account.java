package com.hamzahuda.ledger.account;

import jakarta.persistence.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "accounts")
public class Account {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(updatable = false)
    private UUID ownerId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, updatable = false)
    private AccountType type;

    @Column(updatable = false)
    private String systemCode;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, updatable = false)
    private Direction normality;

    @Column(nullable = false)
    private long balanceMinor;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    protected Account() {
    }

    private Account(UUID ownerId) {
        this.ownerId = Objects.requireNonNull(ownerId, "ownerId");
        this.type = AccountType.CUSTOMER;
        this.normality = Direction.CREDIT;
        this.balanceMinor = 0;
    }

    /** Creates an empty wallet for a user */
    public static Account customerWallet(UUID ownerId) {
        return new Account(ownerId);
    }

    /**
     * Applies one ledger entry to the cached balance.
     * An entry on the account's normal side increases it; the opposite side decreases it.
     * @throws InsufficientFundsException if a customer wallet would go below zero
     */
    public void apply(Direction direction, long amountMinor) {
        Objects.requireNonNull(direction, "direction");
        if (amountMinor <= 0) {
            throw new IllegalArgumentException("amountMinor must be positive");
        }
        long signed = direction == normality ? amountMinor : -amountMinor;
        long newBalance = Math.addExact(balanceMinor, signed);
        if (isCustomer() && newBalance < 0) {
            throw new InsufficientFundsException(id);
        }
        this.balanceMinor = newBalance;
    }

    public boolean isCustomer() { return type == AccountType.CUSTOMER; }
    public boolean isSystem() { return type == AccountType.SYSTEM; }

    public boolean isOwnedBy(UUID userId) {
        return ownerId != null && ownerId.equals(userId);
    }

    public UUID getId() { return id; }
    public UUID getOwnerId() { return ownerId; }
    public AccountType getType() { return type; }
    public String getSystemCode() { return systemCode; }
    public Direction getNormality() { return normality; }
    public long getBalanceMinor() { return balanceMinor; }
    public Instant getCreatedAt() { return createdAt; }
}