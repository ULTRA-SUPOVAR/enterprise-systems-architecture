package ru.lab2.organization.messaging;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuditLogWriter {
    private final JdbcTemplate jdbc;
    private final ChangeEventCodec codec;

    public AuditLogWriter(JdbcTemplate jdbc, ChangeEventCodec codec) {
        this.jdbc = jdbc;
        this.codec = codec;
    }

    @Transactional
    public void write(ChangeEvent event) {
        jdbc.update("""
                INSERT INTO public.change_log
                    (event_id, occurred_at, operation, entity_type, entity_id, values_snapshot)
                VALUES (?::uuid, ?::timestamptz, ?, ?, ?, ?::jsonb)
                ON CONFLICT (event_id) DO NOTHING
                """, event.eventId().toString(), event.occurredAt().toString(),
                event.operation().name(), event.entityType().name(), event.entityId(), codec.snapshot(event));
    }
}
