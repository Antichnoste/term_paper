WITH places(name, depot) AS (
    VALUES ('Мыс', 'Склад на Мысе'),
           ('Створки', 'Склад в Створках'),
           ('Седло', 'Склад Седла'),
           ('Ребро', 'Склад Ребра'),
           ('Хребтовка', 'Склад Хребтовки'),
           ('Сердечник', 'Склад Сердечника'),
           ('Утроба', 'Склад Утробы'),
           ('Жерло', 'Склад Жерла'),
           ('Почка', 'Склад Почки'),
           ('Склады', 'Складской двор'),
           ('Станция', 'Склад на станции'),
           ('Дубильщики', 'Склад Дубильщиков'),
           ('Жильники', 'Склад Жильников'),
           ('Сырые застройки', 'Склад Сырых застроек')
), added AS (
    INSERT INTO pathologic_district (name)
    SELECT name FROM places p
    WHERE NOT EXISTS (SELECT FROM pathologic_district d WHERE d.name = p.name)
    RETURNING district_id, name
), depots AS (
    INSERT INTO pathologic_warehouse (name, district_id)
    SELECT depot, district_id FROM added JOIN places USING (name)
)
INSERT INTO pathologic_assessment (district_id, doctor_id, state, recommendation, reason)
SELECT district_id, (SELECT user_id FROM pathologic_app_user WHERE login = 'doctor' AND role = 'doctor'),
       'safe', 'clear', 'Заболевших нет'
FROM added;
