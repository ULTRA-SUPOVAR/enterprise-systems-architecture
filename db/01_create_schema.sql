-- Из папки app: psql -U lab1_user -d lab1 -v ON_ERROR_STOP=1 -f db/01_create_schema.sql
-- Первый запуск создаёт структуру. Повторный запуск ничего не пересоздаёт.
\set ON_ERROR_STOP on
\encoding UTF8
\echo 'Создание таблиц departments и employees'

BEGIN;

DO $$
BEGIN
    IF current_database() <> 'lab1' OR current_user <> 'lab1_user' THEN
        RAISE EXCEPTION 'Подключитесь к базе lab1 под пользователем lab1_user';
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
    -- NULL разрешён для корня; непосредственная ссылка на себя запрещена.
    CONSTRAINT ck_departments_not_own_parent
        CHECK (parent_id <> id),
    CONSTRAINT fk_departments_parent
        FOREIGN KEY (parent_id) REFERENCES public.departments (id)
        ON DELETE RESTRICT,
    -- Одинаковые названия допустимы в разных ветках, но не у одного родителя.
    CONSTRAINT uq_departments_sibling_name UNIQUE (parent_id, name)
);

-- Не более одного корня; удаление и перемещение корня запрещает EJB.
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
    -- Учебная проверка общей формы адреса, не полная проверка по стандартам email.
    CONSTRAINT ck_employees_email
        CHECK (
            email = btrim(email)
            AND email ~ '^[^[:space:]@]+@[^[:space:]@]+[.][^[:space:]@]+$'
        ),
    CONSTRAINT fk_employees_department
        FOREIGN KEY (department_id) REFERENCES public.departments (id)
        ON DELETE RESTRICT
);

-- Адреса User@example.test и user@example.test считаем одним адресом.
CREATE UNIQUE INDEX uq_employees_email_lower
    ON public.employees (lower(email));

-- Внешний ключ сам по себе не создаёт индекс на ссылающемся столбце.
CREATE INDEX ix_employees_department_id
    ON public.employees (department_id);

-- Индекс для parent_id уже есть: это начало ключа uq_departments_sibling_name.
COMMENT ON TABLE public.departments IS
    'Подразделения организации. Корневой узел условно представляет компанию.';
COMMENT ON COLUMN public.departments.parent_id IS
    'Родительское подразделение; NULL только у корня.';
COMMENT ON TABLE public.employees IS
    'Сотрудники, каждый закреплён за одним подразделением.';

COMMIT;
\echo 'Структура создана. Следующий файл: db/02_seed_data.sql'
