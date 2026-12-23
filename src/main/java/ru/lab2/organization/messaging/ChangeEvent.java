package ru.lab2.organization.messaging;

import ru.lab2.organization.model.Department;
import ru.lab2.organization.model.Employee;
import java.time.Instant;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/** Снимок сущности на момент изменения. */
public record ChangeEvent(int version, UUID eventId, Instant occurredAt, Operation operation,
                          EntityType entityType, Long entityId, Map<String, Object> values) {
    public enum Operation { INSERT, UPDATE, DELETE }
    public enum EntityType { Department, Employee }

    public ChangeEvent {
        if (values != null) {
            values = Collections.unmodifiableMap(new LinkedHashMap<>(values));
        }
    }

    public static ChangeEvent of(Operation operation, Department entity) {
        Map<String, Object> values = new LinkedHashMap<>();
        values.put("name", entity.getName());
        values.put("description", entity.getDescription());
        values.put("parentId", entity.getParent() == null ? null : entity.getParent().getId());
        return new ChangeEvent(1, UUID.randomUUID(), Instant.now(), operation,
                EntityType.Department, entity.getId(), values);
    }

    public static ChangeEvent of(Operation operation, Employee entity) {
        Map<String, Object> values = new LinkedHashMap<>();
        values.put("fullName", entity.getFullName());
        values.put("email", entity.getEmail());
        values.put("jobTitle", entity.getJobTitle());
        values.put("departmentId", entity.getDepartment().getId());
        return new ChangeEvent(1, UUID.randomUUID(), Instant.now(), operation,
                EntityType.Employee, entity.getId(), values);
    }
}
