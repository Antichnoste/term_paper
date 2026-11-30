-- Идентификаторы получаем из последовательностей через RETURNING.
DO $$
DECLARE
    d1 int;
    d2 int;
    d3 int;
    coordinator int;
    doctor int;
    keeper int;
    courier int;
    resident int;
    meat int;
    medicine int;
    protection int;
    central int;
    target int;
    a int;
    trip int;
    req int;
    expedition_key int;
BEGIN
    INSERT INTO district (name)
        VALUES ('Кожевенный')
    RETURNING
        district_id INTO d1;
    INSERT INTO district (name)
        VALUES ('Заводской')
    RETURNING
        district_id INTO d2;
    INSERT INTO district (name)
        VALUES ('Каменный')
    RETURNING
        district_id INTO d3;
    INSERT INTO app_user (login, password_hash, name, role, district_id)
        VALUES ('coordinator', '$2a$12$R9h/cIPz0gi.URNNX3kh2OPST9/PgBkqquzi.Ss7KIUgO2t0jWMUW', 'Координатор', 'coordinator', d1)
    RETURNING
        user_id INTO coordinator;
    INSERT INTO app_user (login, password_hash, name, role, district_id)
        VALUES ('doctor', '$2a$12$R9h/cIPz0gi.URNNX3kh2OPST9/PgBkqquzi.Ss7KIUgO2t0jWMUW', 'Врач', 'doctor', d1)
    RETURNING
        user_id INTO doctor;
    INSERT INTO app_user (login, password_hash, name, role, district_id)
        VALUES ('keeper', '$2a$12$R9h/cIPz0gi.URNNX3kh2OPST9/PgBkqquzi.Ss7KIUgO2t0jWMUW', 'Кладовщик', 'storekeeper', d2)
    RETURNING
        user_id INTO keeper;
    INSERT INTO app_user (login, password_hash, name, role, district_id)
        VALUES ('courier', '$2a$12$R9h/cIPz0gi.URNNX3kh2OPST9/PgBkqquzi.Ss7KIUgO2t0jWMUW', 'Курьер', 'courier', d2)
    RETURNING
        user_id INTO courier;
    INSERT INTO app_user (login, password_hash, name, role, district_id)
        VALUES ('resident', '$2a$12$R9h/cIPz0gi.URNNX3kh2OPST9/PgBkqquzi.Ss7KIUgO2t0jWMUW', 'Житель', 'resident', d1)
    RETURNING
        user_id INTO resident;

    INSERT INTO resource_type (name, unit, is_meat)
        VALUES ('Мясо', 'кг', true)
    RETURNING
        resource_type_id INTO meat;
    INSERT INTO resource_type (name, unit, is_meat)
        VALUES ('Лекарства', 'упаковка', false)
    RETURNING
        resource_type_id INTO medicine;
    INSERT INTO resource_type (name, unit)
        VALUES ('Средства защиты', 'шт')
    RETURNING
        resource_type_id INTO protection;
    INSERT INTO resource_type (name, unit)
        VALUES ('Дезинфекция', 'л');
    INSERT INTO warehouse (name, district_id, is_central)
        VALUES ('Центральный склад', d2, true)
    RETURNING
        warehouse_id INTO central;
    INSERT INTO warehouse (name, district_id)
        VALUES ('Склад Кожевенного', d1),
        ('Склад Заводского', d2),
        ('Склад Каменного', d3);
    INSERT INTO warehouse (name, district_id)
        VALUES ('Резервный склад Кожевенного', d1)
    RETURNING
        warehouse_id INTO target;

    INSERT INTO assessment (district_id, doctor_id, state, recommendation, reason)
        VALUES (d1, doctor, 'infected', 'quarantine', 'Обнаружены заболевшие')
    RETURNING
        assessment_id INTO a;
    INSERT INTO assessment (district_id, doctor_id, state, recommendation, reason)
        VALUES (d2, doctor, 'safe', 'clear', 'Заболевших нет'),
        (d3, doctor, 'safe', 'clear', 'Район обследован');
    PERFORM
        change_quarantine (d1, a, 'create', 'Ограничить выход из района', 'Рекомендация врача', coordinator);
    INSERT INTO medical_visit (patient_id, doctor_id, scheduled_at, status, symptoms, health_state, prescription, examined_at)
        VALUES (resident, doctor, clock_timestamp() - interval '2 days', 'completed', 'Симптомов нет', 'healthy', 'Наблюдение', clock_timestamp() - interval '2 days');

    INSERT INTO courier_trip (kind, pickup_point, courier_id, coordinator_id, status)
        VALUES ('station', 'Железнодорожная станция', courier, coordinator, 'in_transit')
    RETURNING
        trip_id INTO trip;
    INSERT INTO trip_item (trip_id, resource_type_id, planned_quantity, actual_quantity)
        VALUES (trip, medicine, 100, 100),
        (trip, protection, 50, 50);
    CALL finish_trip (trip, 'Припасы доставлены', courier);
    PERFORM
        receive_resource (trip, medicine, keeper),
        receive_resource (trip, protection, keeper);
    INSERT INTO courier_trip (kind, pickup_point, courier_id, coordinator_id, status)
        VALUES ('abattoir', 'Бойня', courier, coordinator, 'in_transit')
    RETURNING
        trip_id INTO trip;
    INSERT INTO trip_item (trip_id, resource_type_id, planned_quantity, actual_quantity)
        VALUES (trip, meat, 40, 40);
    CALL finish_trip (trip, 'Мясо доставлено', courier);
    INSERT INTO meat_batch (trip_id, resource_type_id, batch_number, quantity, inspected_by, inspection_status, conclusion)
        VALUES (trip, meat, 'MEAT-001', 25, doctor, 'approved', 'Допущена'),
        (trip, meat, 'MEAT-002', 15, doctor, 'approved', 'Допущена');
    PERFORM
        receive_resource (trip, meat, keeper);

    INSERT INTO resource_request (district_id, requester_id, reason, status)
        VALUES (d1, coordinator, 'Обеспечить район', 'assigned')
    RETURNING
        request_id INTO req;
    INSERT INTO request_item (request_id, resource_type_id, quantity)
        VALUES (req, medicine, 10),
        (req, protection, 5);
    INSERT INTO courier_trip (kind, pickup_point, courier_id, coordinator_id, request_id, to_warehouse_id, status)
        VALUES ('district', 'Центральный склад', courier, coordinator, req, target, 'accepted')
    RETURNING
        trip_id INTO trip;
    INSERT INTO trip_item (trip_id, resource_type_id, planned_quantity)
        VALUES (trip, medicine, 10),
        (trip, protection, 5);
    CALL dispatch_delivery (trip, keeper);
    CALL finish_trip (trip, 'Груз передан району', courier);

    INSERT INTO expedition (district_id, coordinator_id, responsible_id, goal, status)
        VALUES (d1, coordinator, doctor, 'Собрать образцы', 'in_progress')
    RETURNING
        expedition_id INTO expedition_key;
    CALL finish_expedition (expedition_key, 'Получены образцы', ARRAY['Образец A', 'Образец B']);
    INSERT INTO experiment (sample_id, doctor_id, goal, result, conclusion)
    SELECT
        sample_id,
        doctor,
        'Проверить образец',
        'uncertain',
        'Результат неопределенный'
    FROM
        sample
    WHERE
        expedition_id = expedition_key
        AND label = 'Образец A';
    UPDATE
        app_user
    SET
        exit_allowed = true,
        permission_reason = 'Выход разрешен после осмотра'
    WHERE
        user_id = resident;
    INSERT INTO relocation (resident_id, from_district_id, to_district_id, coordinator_id, reason)
        VALUES (resident, d1, d2, coordinator, 'Переселить в безопасный район');
END
$$;

