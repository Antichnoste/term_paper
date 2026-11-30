INSERT INTO district(name) VALUES ('Кожевенный'), ('Заводской'), ('Каменный');

INSERT INTO app_user(login, name, role, district_id, password_hash)
SELECT login, name, role, district_id, '$2a$12$R9h/cIPz0gi.URNNX3kh2OPST9/PgBkqquzi.Ss7KIUgO2t0jWMUW'
FROM (VALUES
 ('coordinator', 'Координатор', 'coordinator', 1),
 ('doctor', 'Врач', 'doctor', 1),
 ('keeper', 'Кладовщик', 'storekeeper', 2),
 ('courier', 'Курьер', 'courier', 2),
 ('resident', 'Житель', 'resident', 1)
) AS fixture(login, name, role, district_id);

INSERT INTO resource(name, unit, is_meat) VALUES
 ('Мясо', 'кг', true), ('Лекарства', 'упаковка', false), ('Средства защиты', 'шт', false), ('Дезинфекция', 'л', false);
INSERT INTO warehouse(name, district_id) VALUES
 ('Центральный склад', NULL), ('Склад Кожевенного', 1), ('Склад Заводского', 2), ('Склад Каменного', 3);

INSERT INTO assessment(district_id, doctor_id, state, recommendation, reason) VALUES
 (1, 2, 'infected', 'quarantine', 'Обнаружены заболевшие'),
 (2, 2, 'safe', 'clear', 'Заболевших нет'), (3, 2, 'safe', 'clear', 'Район обследован');
SELECT change_quarantine(1, 1, 'create', 'Ограничить выход из района', 'Рекомендация врача', 1);
INSERT INTO medical_visit(patient_id, doctor_id, scheduled_at, status, symptoms, health_state, prescription, examined_at)
VALUES (5, 2, now()-interval '2 days', 'completed', 'Симптомов нет', 'healthy', 'Наблюдение', now()-interval '2 days');

-- Две поставки и доставка в район.
INSERT INTO courier_trip(kind, destination, pickup_point, courier_id, coordinator_id, status) VALUES
 ('station', 'Железнодорожная станция', 'Железнодорожная станция', 4, 1, 'in_transit'), ('abattoir', 'Бойня', 'Бойня', 4, 1, 'in_transit');
INSERT INTO trip_item VALUES (1, 2, 100, 100), (1, 3, 50, 50), (2, 1, 40, 40);
CALL finish_trip(1, 'Припасы доставлены', 4);
CALL finish_trip(2, 'Мясо доставлено', 4);
SELECT receive_resource(1, 2, 3), receive_resource(1, 3, 3);
INSERT INTO meat_batch(trip_id, resource_id, batch_number, quantity, inspected_by, inspection_status, conclusion) VALUES
 (2, 1, 'MEAT-001', 25, 2, 'approved', 'Допущена'), (2, 1, 'MEAT-002', 15, 2, 'approved', 'Допущена');
SELECT receive_resource(2, 1, 3);

INSERT INTO resource_request(district_id, requester_id, reason, status) VALUES (1, 1, 'Обеспечить район', 'assigned');
INSERT INTO request_item VALUES (1, 2, 10), (1, 3, 5);
INSERT INTO courier_trip(kind, destination, pickup_point, courier_id, coordinator_id, request_id, status)
VALUES ('district', 'Кожевенный', 'Центральный склад', 4, 1, 1, 'accepted');
INSERT INTO trip_item(trip_id, resource_id, planned_quantity) VALUES (3, 2, 10), (3, 3, 5);
CALL dispatch_delivery(3, 3);
CALL finish_trip(3, 'Груз передан району', 4);

INSERT INTO expedition(district_id, coordinator_id, responsible_id, goal, status)
VALUES (1, 1, 2, 'Собрать образцы', 'in_progress');
CALL finish_expedition(1, 'Получены образцы', ARRAY['Образец A', 'Образец B']);
INSERT INTO experiment(sample_id, doctor_id, goal, result, conclusion)
VALUES (1, 2, 'Проверить образец', 'uncertain', 'Нужна повторная проверка');
INSERT INTO relocation(resident_id, from_district_id, to_district_id, coordinator_id, reason, exit_permission)
VALUES (5, 1, 2, 1, 'Переселить в безопасный район', 'Выход разрешен после осмотра');

INSERT INTO notification(user_id, version_id, message)
SELECT user_id, 1, 'В вашем районе введен карантин' FROM app_user WHERE district_id = 1;
INSERT INTO notification(user_id, visit_id, message) VALUES (5, 1, 'Опубликован результат осмотра');
INSERT INTO audit_log(user_id, table_name, operation, record_key) VALUES (1, 'quarantine_order', 'INSERT', '1');
