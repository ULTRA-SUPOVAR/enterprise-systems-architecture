-- Из папки app: psql -U lab2_user -d lab2 -v ON_ERROR_STOP=1 -f db/01_create_schema.sql
-- Первый запуск создаёт структуру. Повторный запуск ничего не пересоздаёт.
\set ON_ERROR_STOP on
\encoding UTF8
\echo 'Создание таблиц departments и employees'

BEGIN;

DO $$
BEGIN
    IF current_database() <> 'lab2' OR current_user <> 'lab2_user' THEN
        RAISE EXCEPTION 'Подключитесь к базе lab2 под пользователем lab2_user';
    END IF;
    IF to_regclass('public.departments') IS NOT NULL
       OR to_regclass('public.employees') IS NOT NULL THEN
        RAISE EXCEPTION 'Таблицы уже существуют. Повторное создание не требуется; данные не удалены';
    END IF;
END;
$$;

CREATE TABLE public.departments (
    id          bigint GENERATED ALWAYS AS IDENTITY,
    name        varchar(120) NOT NULL,
    description varchar(500),
    parent_id   bigint,

    CONSTRAINT pk_departments PRIMARY KEY (id),
    CONSTRAINT ck_departments_name
        CHECK (name = btrim(name) AND name <> ''),
    CONSTRAINT ck_departments_not_own_parent
        CHECK (parent_id <> id),
    CONSTRAINT fk_departments_parent
        FOREIGN KEY (parent_id) REFERENCES public.departments (id)
        ON DELETE RESTRICT,
    CONSTRAINT uq_departments_sibling_name UNIQUE (parent_id, name)
);

CREATE UNIQUE INDEX uq_departments_one_root
    ON public.departments ((1))
    WHERE parent_id IS NULL;

CREATE TABLE public.employees (
    id            bigint GENERATED ALWAYS AS IDENTITY,
    full_name     varchar(200) NOT NULL,
    email         varchar(254) NOT NULL,
    job_title     varchar(120) NOT NULL,
    department_id bigint NOT NULL,

    CONSTRAINT pk_employees PRIMARY KEY (id),
    CONSTRAINT ck_employees_full_name
        CHECK (full_name = btrim(full_name) AND full_name <> ''),
    CONSTRAINT ck_employees_job_title
        CHECK (job_title = btrim(job_title) AND job_title <> ''),
    CONSTRAINT ck_employees_email
        CHECK (
            email = btrim(email)
            AND email ~ '^[^[:space:]@]+@[^[:space:]@]+[.][^[:space:]@]+$'
        ),
    CONSTRAINT fk_employees_department
        FOREIGN KEY (department_id) REFERENCES public.departments (id)
        ON DELETE RESTRICT
);

CREATE UNIQUE INDEX uq_employees_email_lower
    ON public.employees (lower(email));

CREATE INDEX ix_employees_department_id
    ON public.employees (department_id);

COMMIT;
\echo 'Структура создана. Следующий файл: db/02_seed_data.sql'
