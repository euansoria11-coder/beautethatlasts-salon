package com.beautethatlasts.salon.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.beautethatlasts.salon.model.SalonService;

public interface SalonServiceRepository extends JpaRepository<SalonService, Long> {

    Optional<SalonService> findByCodeAndActiveTrue(String code);

    boolean existsByCode(String code);

    List<SalonService> findAllByActiveTrueOrderByNameAsc();
}
