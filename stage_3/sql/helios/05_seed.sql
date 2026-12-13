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
    INSERT INTO pathologic_district (name)
        VALUES ('Кожевенный')
    RETURNING
        district_id INTO d1;
    INSERT INTO pathologic_district (name)
        VALUES ('Заводы')
    RETURNING
        district_id INTO d2;
    INSERT INTO pathologic_district (name)
        VALUES ('Площадь Мост')
    RETURNING
        district_id INTO d3;
    INSERT INTO pathologic_app_user (login, password_hash, name, role, district_id)
        VALUES ('coordinator', '$2y$12$14whcMQP31kBY3Ew1vJ4v.1UaRrRjZsPguVi6iWhNIBKzU0g1vGs.', 'Координатор', 'coordinator', d1)
    RETURNING
        user_id INTO coordinator;
    INSERT INTO pathologic_app_user (login, password_hash, name, role, district_id)
        VALUES ('doctor', '$2y$12$14whcMQP31kBY3Ew1vJ4v.1UaRrRjZsPguVi6iWhNIBKzU0g1vGs.', 'Врач', 'doctor', d1)
    RETURNING
        user_id INTO doctor;
    INSERT INTO pathologic_app_user (login, password_hash, name, role, district_id)
        VALUES ('keeper', '$2y$12$14whcMQP31kBY3Ew1vJ4v.1UaRrRjZsPguVi6iWhNIBKzU0g1vGs.', 'Кладовщик', 'storekeeper', d2)
    RETURNING
        user_id INTO keeper;
    INSERT INTO pathologic_app_user (login, password_hash, name, role, district_id)
        VALUES ('courier', '$2y$12$14whcMQP31kBY3Ew1vJ4v.1UaRrRjZsPguVi6iWhNIBKzU0g1vGs.', 'Курьер', 'courier', d2)
    RETURNING
        user_id INTO courier;
    INSERT INTO pathologic_app_user (login, password_hash, name, role, district_id)
        VALUES ('resident', '$2y$12$14whcMQP31kBY3Ew1vJ4v.1UaRrRjZsPguVi6iWhNIBKzU0g1vGs.', 'Житель', 'resident', d1)
    RETURNING
        user_id INTO resident;
    INSERT INTO pathologic_app_user (login, password_hash, name, role, district_id)
        VALUES ('admin', '$2y$12$14whcMQP31kBY3Ew1vJ4v.1UaRrRjZsPguVi6iWhNIBKzU0g1vGs.', 'Администратор', 'admin', d1);

    INSERT INTO pathologic_resource_type (name, unit, is_meat)
        VALUES ('Мясо', 'кг', true)
    RETURNING
        resource_type_id INTO meat;
    INSERT INTO pathologic_resource_type (name, unit, is_meat)
        VALUES ('Лекарства', 'уп.', false)
    RETURNING
        resource_type_id INTO medicine;
    INSERT INTO pathologic_resource_type (name, unit)
        VALUES ('Средства защиты', 'шт')
    RETURNING
        resource_type_id INTO protection;
    INSERT INTO pathologic_resource_type (name, unit)
        VALUES ('Дезинфекция', 'л');
    INSERT INTO pathologic_warehouse (name, district_id, is_central)
        VALUES ('Центральный склад', d2, true)
    RETURNING
        warehouse_id INTO central;
    INSERT INTO pathologic_warehouse (name, district_id)
        VALUES ('Склад Кожевенного', d1),
        ('Склад Заводов', d2),
        ('Склад на площади Мост', d3);
    INSERT INTO pathologic_warehouse (name, district_id)
        VALUES ('Резервный склад Кожевенного', d1)
    RETURNING
        warehouse_id INTO target;

    INSERT INTO pathologic_assessment (district_id, doctor_id, state, recommendation, reason)
        VALUES (d1, doctor, 'infected', 'quarantine', 'Обнаружены заболевшие')
    RETURNING
        assessment_id INTO a;
    INSERT INTO pathologic_assessment (district_id, doctor_id, state, recommendation, reason)
        VALUES (d2, doctor, 'safe', 'clear', 'Заболевших нет'),
        (d3, doctor, 'safe', 'clear', 'Район обследован');
    PERFORM
        pathologic_change_quarantine (d1, a, 'create', 'Ограничить выход из района', 'Рекомендация врача', coordinator);
    INSERT INTO pathologic_medical_visit (patient_id, doctor_id, scheduled_at, status, symptoms, health_state, prescription, examined_at)
        VALUES (resident, doctor, clock_timestamp() - interval '2 days', 'completed', 'Симптомов нет', 'healthy', 'Наблюдение', clock_timestamp() - interval '2 days');

    INSERT INTO pathologic_courier_trip (kind, pickup_point, courier_id, coordinator_id, status)
        VALUES ('station', 'Железнодорожная станция', courier, coordinator, 'in_transit')
    RETURNING
        trip_id INTO trip;
    INSERT INTO pathologic_trip_item (trip_id, resource_type_id, planned_quantity, actual_quantity)
        VALUES (trip, medicine, 100, 100),
        (trip, protection, 50, 50);
    CALL pathologic_finish_trip (trip, 'Припасы доставлены', courier);
    PERFORM
        pathologic_receive_resource (trip, medicine, keeper),
        pathologic_receive_resource (trip, protection, keeper);
    INSERT INTO pathologic_courier_trip (kind, pickup_point, courier_id, coordinator_id, status)
        VALUES ('abattoir', 'Бойни', courier, coordinator, 'in_transit')
    RETURNING
        trip_id INTO trip;
    INSERT INTO pathologic_trip_item (trip_id, resource_type_id, planned_quantity, actual_quantity)
        VALUES (trip, meat, 40, 40);
    CALL pathologic_finish_trip (trip, 'Мясо доставлено', courier);
    INSERT INTO pathologic_meat_batch (trip_id, resource_type_id, batch_number, quantity, inspected_by, inspection_status, conclusion)
        VALUES (trip, meat, 'MEAT-001', 25, doctor, 'approved', 'Допущена'),
        (trip, meat, 'MEAT-002', 15, doctor, 'approved', 'Допущена');
    PERFORM
        pathologic_receive_resource (trip, meat, keeper);

    INSERT INTO pathologic_resource_request (district_id, requester_id, reason, status)
        VALUES (d1, coordinator, 'Обеспечить район', 'assigned')
    RETURNING
        request_id INTO req;
    INSERT INTO pathologic_request_item (request_id, resource_type_id, quantity)
        VALUES (req, medicine, 10),
        (req, protection, 5);
    INSERT INTO pathologic_courier_trip (kind, pickup_point, courier_id, coordinator_id, request_id, to_warehouse_id, status)
        VALUES ('district', 'Центральный склад', courier, coordinator, req, target, 'accepted')
    RETURNING
        trip_id INTO trip;
    INSERT INTO pathologic_trip_item (trip_id, resource_type_id, planned_quantity)
        VALUES (trip, medicine, 10),
        (trip, protection, 5);
    CALL pathologic_dispatch_delivery (trip, keeper);
    CALL pathologic_finish_trip (trip, 'Груз передан району', courier);
    INSERT INTO pathologic_audit_log (user_id, table_name, operation, record_key)
        VALUES (courier, 'resource_request', 'FINISH', req::text);

    INSERT INTO pathologic_expedition (district_id, coordinator_id, responsible_id, goal, status)
        VALUES (d1, coordinator, doctor, 'Собрать образцы', 'in_progress')
    RETURNING
        expedition_id INTO expedition_key;
    CALL pathologic_finish_expedition (expedition_key, 'Получены образцы', ARRAY['Образец A', 'Образец B']);
    INSERT INTO pathologic_experiment (sample_id, doctor_id, goal, result, conclusion)
    SELECT
        sample_id,
        doctor,
        'Проверить образец',
        'uncertain',
        'Результат неопределенный'
    FROM
        pathologic_sample
    WHERE
        expedition_id = expedition_key
        AND label = 'Образец A';
    UPDATE
        pathologic_app_user
    SET
        exit_allowed = true,
        permission_reason = 'Осмотр пройден'
    WHERE
        user_id = resident;
    INSERT INTO pathologic_audit_log (user_id, table_name, operation, record_key)
        VALUES (coordinator, 'app_user', 'EXIT_PERMISSION', resident::text);
    INSERT INTO pathologic_relocation (resident_id, from_district_id, to_district_id, coordinator_id, reason)
        VALUES (resident, d1, d2, coordinator, 'Переселить в безопасный район');
END
$$;
