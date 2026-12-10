package com.beautethatlasts.salon.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.beautethatlasts.salon.model.ChangeAuditEvent;

public interface ChangeAuditEventRepository extends JpaRepository<ChangeAuditEvent, Long> {

    List<ChangeAuditEvent> findAllByOrderByOccurredAtDesc();

    List<ChangeAuditEvent> findAllByEntityTypeAndEntityIdOrderByOccurredAtDesc(
            String entityType, String entityId);
}
