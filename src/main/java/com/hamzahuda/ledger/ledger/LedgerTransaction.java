package com.hamzahuda.ledger.ledger;

import com.hamzahuda.ledger.account.Direction;
import jakarta.persistence.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.Immutable;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * One business event that moves money, made up of two or more entries.
 * Build it, add all its entries, then save it once: entries are saved with it
 * (cascade), and the database checks at commit that they balance.
 * After that it can never be changed.
 */
@Entity
@Immutable
@Table(name = "ledger_transactions")
public class LedgerTransaction {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TransactionType type;

    private String description;

    private UUID initiatedBy;

    private UUID reversesId;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @OneToMany(mappedBy = "transaction", cascade = CascadeType.PERSIST)
    private List<LedgerEntry> entries = new ArrayList<>();

    protected LedgerTransaction() {
    }

    /** Creates a deposit, withdrawal or transfer. Use {@link #reversalOf} for reversals. */
    public LedgerTransaction(TransactionType type, String description, UUID initiatedBy) {
        this(type, description, initiatedBy, null);
    }

    private LedgerTransaction(TransactionType type, String description, UUID initiatedBy, UUID reversesId) {
        this.type = Objects.requireNonNull(type, "type");
        if ((type == TransactionType.REVERSAL) == (reversesId == null)) {
            throw new IllegalArgumentException(
                    "A REVERSAL must reference the transaction it reverses, and only a REVERSAL may");
        }
        this.description = description;
        this.initiatedBy = initiatedBy;
        this.reversesId = reversesId;
    }

    public static LedgerTransaction reversalOf(UUID originalTransactionId, String description, UUID initiatedBy) {
        return new LedgerTransaction(TransactionType.REVERSAL, description, initiatedBy,
                Objects.requireNonNull(originalTransactionId, "originalTransactionId"));
    }

    public void addEntry(UUID accountId, Direction direction, long amountMinor) {
        if (id != null) {
            throw new IllegalStateException("Cannot add entries to a transaction that has already been saved");
        }
        entries.add(new LedgerEntry(this, accountId, direction, amountMinor));
    }

    /** Read-only view; use {@link #addEntry} to add entries. */
    public List<LedgerEntry> getEntries() {
        return Collections.unmodifiableList(entries);
    }

    public UUID getId() {
        return id;
    }

    public TransactionType getType() {
        return type;
    }

    public String getDescription() {
        return description;
    }

    public UUID getInitiatedBy() {
        return initiatedBy;
    }

    public UUID getReversesId() {
        return reversesId;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
