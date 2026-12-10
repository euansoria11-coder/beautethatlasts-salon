package com.beautethatlasts.salon.repository;

import java.util.List;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import com.beautethatlasts.salon.model.InventoryMovement;

public interface InventoryMovementRepository extends JpaRepository<InventoryMovement, Long> {

    List<InventoryMovement> findAllByInventoryItemIdOrderByCreatedAtDesc(Long inventoryItemId);

    @EntityGraph(attributePaths = "inventoryItem")
    List<InventoryMovement> findAllByOrderByCreatedAtDesc();
}
