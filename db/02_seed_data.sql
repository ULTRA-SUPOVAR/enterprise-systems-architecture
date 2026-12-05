-- Выполнять после 01_create_schema.sql, только для пустых таблиц.
-- Все люди и контакты в этом наборе демонстрационные.
\set ON_ERROR_STOP on
\encoding UTF8
\echo 'Заполнение демонстрационной структуры компании'

BEGIN;

DO $$
BEGIN
    IF current_database() <> 'lab1' OR current_user <> 'lab1_user' THEN
        RAISE EXCEPTION 'Подключитесь к базе lab1 под пользователем lab1_user';
    END IF;
    IF EXISTS (SELECT 1 FROM public.departments)
       OR EXISTS (SELECT 1 FROM public.employees) THEN
        RAISE EXCEPTION 'Таблицы уже содержат данные. Повторное заполнение остановлено; данные не изменены';
    END IF;
END;
$$;

-- Уровень 0: единственный корень.
INSERT INTO public.departments (name, description, parent_id)
VALUES ('ООО «Рога и Копыта»', 'Корневой узел учебной организации', NULL);

-- Уровень 1: идентификатор корня получаем запросом, а не задаём вручную.
INSERT INTO public.departments (name, description, parent_id)
SELECT sample.name, sample.description, root.id
FROM (VALUES
    (1, 'Бухгалтерия',  'Бухгалтерский учёт и отчётность'),
    (2, 'Отдел продаж', 'Работа с клиентами и продажами'),
    (3, 'ИТ-отдел',     'Разработка и сопровождение информационных систем')
) AS sample(sort_order, name, description)
CROSS JOIN public.departments AS root
WHERE root.parent_id IS NULL
ORDER BY sample.sort_order;

-- Уровень 2. Родителя ищем именно среди непосредственных детей корня.
INSERT INTO public.departments (name, description, parent_id)
SELECT sample.name, sample.description, parent.id
FROM (VALUES
    (1, 'Отдел продаж', 'Розничные продажи',     'Работа с розничными клиентами'),
    (2, 'Отдел продаж', 'Корпоративные продажи', 'Работа с организациями'),
    (3, 'ИТ-отдел',     'Разработка',            'Разработка корпоративных приложений'),
    (4, 'ИТ-отдел',     'Техническая поддержка', 'Поддержка пользователей')
) AS sample(sort_order, parent_name, name, description)
JOIN public.departments AS parent ON parent.name = sample.parent_name
JOIN public.departments AS root
    ON root.id = parent.parent_id AND root.parent_id IS NULL
ORDER BY sample.sort_order;

-- Сотрудников сопоставляем с полным путём к подразделению.
-- Это не требует глобально уникальных названий подразделений.
WITH RECURSIVE department_paths AS (
    SELECT id, ARRAY[name::text] AS name_path
    FROM public.departments
    WHERE parent_id IS NULL

    UNION ALL

    SELECT child.id, parent.name_path || child.name::text
    FROM public.departments AS child
    JOIN department_paths AS parent ON child.parent_id = parent.id
)
INSERT INTO public.employees (full_name, email, job_title, department_id)
SELECT sample.full_name, sample.email, sample.job_title, department_paths.id
FROM (VALUES
    (1, 'Иван Петров',     'director@example.test',     'Генеральный директор',
        ARRAY['ООО «Рога и Копыта»']::text[]),
    (2, 'Анна Смирнова',   'accountant@example.test',   'Главный бухгалтер',
        ARRAY['ООО «Рога и Копыта»', 'Бухгалтерия']::text[]),
    (3, 'Сергей Волков',   'sales.head@example.test',   'Руководитель отдела продаж',
        ARRAY['ООО «Рога и Копыта»', 'Отдел продаж']::text[]),
    (4, 'Мария Орлова',    'retail@example.test',       'Менеджер розничных продаж',
        ARRAY['ООО «Рога и Копыта»', 'Отдел продаж', 'Розничные продажи']::text[]),
    (5, 'Дмитрий Соколов', 'b2b@example.test',          'Менеджер корпоративных продаж',
        ARRAY['ООО «Рога и Копыта»', 'Отдел продаж', 'Корпоративные продажи']::text[]),
    (6, 'Алексей Морозов', 'it.head@example.test',      'Руководитель ИТ-отдела',
        ARRAY['ООО «Рога и Копыта»', 'ИТ-отдел']::text[]),
    (7, 'Елена Кузнецова', 'dev.lead@example.test',     'Руководитель разработки',
        ARRAY['ООО «Рога и Копыта»', 'ИТ-отдел', 'Разработка']::text[]),
    (8, 'Павел Васильев',  'developer@example.test',    'Java-разработчик',
        ARRAY['ООО «Рога и Копыта»', 'ИТ-отдел', 'Разработка']::text[]),
    (9, 'Ольга Новикова',  'support.lead@example.test', 'Руководитель поддержки',
        ARRAY['ООО «Рога и Копыта»', 'ИТ-отдел', 'Техническая поддержка']::text[]),
    (10, 'Андрей Фёдоров', 'support@example.test',      'Инженер технической поддержки',
        ARRAY['ООО «Рога и Копыта»', 'ИТ-отдел', 'Техническая поддержка']::text[])
) AS sample(sort_order, full_name, email, job_title, department_path)
JOIN department_paths ON department_paths.name_path = sample.department_path
ORDER BY sample.sort_order;

-- Если в сопоставлении путей допущена ошибка, не сохраняем неполный набор.
DO $$
BEGIN
    IF (SELECT count(*) FROM public.departments) <> 8
       OR (SELECT count(*) FROM public.employees) <> 10 THEN
        RAISE EXCEPTION 'Ожидалось 8 подразделений и 10 сотрудников. Заполнение не завершено';
    END IF;
END;
$$;

COMMIT;
\echo 'Сохранены 8 подразделений и 10 сотрудников.'
