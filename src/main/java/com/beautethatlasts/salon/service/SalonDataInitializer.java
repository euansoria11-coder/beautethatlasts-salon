package com.beautethatlasts.salon.service;

import java.math.BigDecimal;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.beautethatlasts.salon.repository.InventoryItemRepository;
import com.beautethatlasts.salon.model.SalonService;
import com.beautethatlasts.salon.repository.SalonServiceRepository;

@Component
public class SalonDataInitializer implements ApplicationRunner {

    private final SalonServiceRepository serviceRepository;
    private final InventoryItemRepository inventoryRepository;
    private final SalonOperationsService operationsService;
    private final boolean seedInventory;

    public SalonDataInitializer(
            SalonServiceRepository serviceRepository,
            InventoryItemRepository inventoryRepository,
            SalonOperationsService operationsService,
            @Value("${salon.inventory.seed.enabled:true}") boolean seedInventory) {
        this.serviceRepository = serviceRepository;
        this.inventoryRepository = inventoryRepository;
        this.operationsService = operationsService;
        this.seedInventory = seedInventory;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        addDefaultService("CUT", "Signature Cut & Style", "850.00",
                "Wash, tailored cut, blow-dry · 75 min", 75);
        addDefaultService("SILK_PRESS", "Silk Press & Treatment", "1200.00",
                "Deep repair, press, finish · 90 min", 90);
        addDefaultService("BALAYAGE", "Balayage & Tone", "2800.00",
                "Custom color, tone, treatment · 3 hrs", 180);
        if (seedInventory) {
            addDefaultInventoryItem("CON-HYDRATING-SHAMPOO", "Hydrating Shampoo", "mL", 300, 200);
            addDefaultInventoryItem("CON-REPAIR-HAIR-MASK", "Repair Hair Mask", "mL", 180, 150);
            addDefaultInventoryItem("CON-HEAT-PROTECTANT", "Heat Protectant", "mL", 120, 120);
            addDefaultInventoryItem("RET-SHINA-SERUM-50ML", "Shina Serum - 50 mL", "bottle", 18, 8);
        }
    }

    private void addDefaultService(String code, String name, String price, String description, int duration) {
        if (!serviceRepository.existsByCode(code)) {
            serviceRepository.save(new SalonService(code, name, new BigDecimal(price), description, duration));
        }
    }

    private void addDefaultInventoryItem(String sku, String name, String unit, int quantity, int reorderLevel) {
        if (!inventoryRepository.existsBySku(sku)) {
            operationsService.addInventoryItem(
                    sku, name, unit, quantity, reorderLevel, "system-seed", "SYSTEM");
        }
    }
}
