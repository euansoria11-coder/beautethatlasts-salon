package com.beautethatlasts.salon.model;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

@Entity
@Table(name = "inventory_movements")
public class InventoryMovement {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "inventory_item_id", nullable = false)
    private InventoryItem inventoryItem;

    @Enumerated(EnumType.STRING)
    @Column(name = "movement_type", nullable = false, length = 20)
    private InventoryMovementType type;

    @Column(nullable = false)
    private int quantityDelta;

    @Column(nullable = false, length = 500)
    private String reason;

    @Column(length = 120)
    private String actor;

    @Column(nullable = false)
    private LocalDateTime createdAt;

    protected InventoryMovement() {
    }

    public InventoryMovement(InventoryItem inventoryItem, InventoryMovementType type,
            int quantityDelta, String reason, String actor) {
        this.inventoryItem = inventoryItem;
        this.type = type;
        this.quantityDelta = quantityDelta;
        this.reason = reason;
        this.actor = actor;
    }

    @PrePersist
    void setCreatedAt() {
        createdAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public InventoryItem getInventoryItem() { return inventoryItem; }
    public InventoryMovementType getType() { return type; }
    public int getQuantityDelta() { return quantityDelta; }
    public String getReason() { return reason; }
    public String getActor() { return actor; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
