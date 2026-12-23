-- Из папки app: psql -U lab2_user -d lab2 -v ON_ERROR_STOP=1 -f db/03_create_change_log.sql
-- Добавляет журнал изменений без изменения существующих данных.
\set ON_ERROR_STOP on
\encoding UTF8
BEGIN;
DO $$
BEGIN
    IF current_database() <> 'lab2' OR current_user <> 'lab2_user' THEN
        RAISE EXCEPTION 'Подключитесь к базе lab2 под пользователем lab2_user';
    END IF;
END;
$$;

CREATE TABLE IF NOT EXISTS public.change_log (
    event_id UUID PRIMARY KEY,
    occurred_at TIMESTAMPTZ NOT NULL,
    operation VARCHAR(10) NOT NULL CHECK (operation IN ('INSERT', 'UPDATE', 'DELETE')),
    entity_type VARCHAR(20) NOT NULL CHECK (entity_type IN ('Department', 'Employee')),
    entity_id BIGINT NOT NULL CHECK (entity_id > 0),
    values_snapshot JSONB NOT NULL CHECK (jsonb_typeof(values_snapshot) = 'object'),
    recorded_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);
COMMIT;
