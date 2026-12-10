package com.beautethatlasts.salon.service;

import java.util.Map;

import org.springframework.stereotype.Service;

import com.beautethatlasts.salon.model.ChangeAuditEvent;
import com.beautethatlasts.salon.repository.ChangeAuditEventRepository;

@Service
public class AuditTrailService {

    private final ChangeAuditEventRepository auditRepository;

    public AuditTrailService(ChangeAuditEventRepository auditRepository) {
        this.auditRepository = auditRepository;
    }

    public void record(String actor, String actorType, String action, String entityType,
            Object entityId, Map<String, ?> before, Map<String, ?> after) {
        auditRepository.save(new ChangeAuditEvent(
                actor,
                actorType,
                action,
                entityType,
                String.valueOf(entityId),
                serialize(before),
                serialize(after)));
    }

    private String serialize(Map<String, ?> state) {
        if (state == null) {
            return null;
        }
        StringBuilder json = new StringBuilder("{");
        boolean first = true;
        for (Map.Entry<String, ?> entry : state.entrySet()) {
            if (!first) {
                json.append(',');
            }
            first = false;
            json.append(quote(entry.getKey())).append(':');
            Object value = entry.getValue();
            if (value == null) {
                json.append("null");
            } else if (value instanceof Number || value instanceof Boolean) {
                json.append(value);
            } else {
                json.append(quote(String.valueOf(value)));
            }
        }
        return json.append('}').toString();
    }

    private String quote(String value) {
        StringBuilder quoted = new StringBuilder("\"");
        for (int index = 0; index < value.length(); index++) {
            char character = value.charAt(index);
            switch (character) {
                case '"' -> quoted.append("\\\"");
                case '\\' -> quoted.append("\\\\");
                case '\b' -> quoted.append("\\b");
                case '\f' -> quoted.append("\\f");
                case '\n' -> quoted.append("\\n");
                case '\r' -> quoted.append("\\r");
                case '\t' -> quoted.append("\\t");
                default -> {
                    if (character < 0x20) {
                        quoted.append(String.format("\\u%04x", (int) character));
                    } else {
                        quoted.append(character);
                    }
                }
            }
        }
        return quoted.append('"').toString();
    }
}
