\set ON_ERROR_STOP on
BEGIN;
SELECT set_config('pathologic.check_count','0',true);

CREATE FUNCTION pg_temp.check_true(ok boolean,label text) RETURNS void LANGUAGE plpgsql AS $$
BEGIN
 IF ok IS NOT TRUE THEN RAISE EXCEPTION 'Проверка не пройдена: %',label; END IF;
 PERFORM set_config('pathologic.check_count',(current_setting('pathologic.check_count')::int+1)::text,true);
END $$;

CREATE FUNCTION pg_temp.expect_failure(command text,expected_state text,label text) RETURNS void LANGUAGE plpgsql AS $$
BEGIN
 BEGIN
  EXECUTE command;
 EXCEPTION WHEN OTHERS THEN
  IF SQLSTATE<>expected_state THEN RAISE EXCEPTION 'Проверка %: ожидался %, получен %: %',label,expected_state,SQLSTATE,SQLERRM; END IF;
  PERFORM pg_temp.check_true(true,label);
  RETURN;
 END;
 RAISE EXCEPTION 'Недопустимая операция прошла: %',label;
END $$;

DO $$
DECLARE d1 int; d2 int; d3 int; doctor int; coordinator int; courier int; keeper int; resident int;
 meat int; medicine int; protection int; central int; target int; other_warehouse int;
 trip int; req int; batch int; move int; expedition_key int; sample_key int; visit int; a int;
 before_time timestamptz; before_balance numeric; old_district int; new_resource int;
BEGIN
 SELECT district_id INTO d1 FROM district WHERE name='Кожевенный';
 SELECT district_id INTO d2 FROM district WHERE name='Заводы';
 SELECT district_id INTO d3 FROM district WHERE name='Площадь Мост';
 SELECT user_id INTO doctor FROM app_user WHERE login='doctor';
 SELECT user_id INTO coordinator FROM app_user WHERE login='coordinator';
 SELECT user_id INTO courier FROM app_user WHERE login='courier';
 SELECT user_id INTO keeper FROM app_user WHERE login='keeper';
 SELECT user_id INTO resident FROM app_user WHERE login='resident';
 SELECT resource_type_id INTO meat FROM resource_type WHERE name='Мясо';
 SELECT resource_type_id INTO medicine FROM resource_type WHERE name='Лекарства';
 SELECT resource_type_id INTO protection FROM resource_type WHERE name='Средства защиты';
 SELECT warehouse_id INTO central FROM warehouse WHERE is_central;
 SELECT warehouse_id INTO target FROM warehouse WHERE name='Резервный склад Кожевенного';
 SELECT warehouse_id INTO other_warehouse FROM warehouse WHERE name='Склад Кожевенного';

 PERFORM pg_temp.check_true((SELECT count(*)=21 FROM information_schema.tables WHERE table_schema=current_schema() AND table_type='BASE TABLE'),'21 таблица');
 PERFORM pg_temp.check_true((SELECT count(*)=139 FROM information_schema.columns WHERE table_schema=current_schema() AND table_name IN (SELECT table_name FROM information_schema.tables WHERE table_schema=current_schema() AND table_type='BASE TABLE')),'139 полей');
 PERFORM pg_temp.check_true((SELECT count(*)=41 FROM pg_constraint WHERE contype='f' AND connamespace=current_schema()::regnamespace),'41 внешний ключ');
 PERFORM pg_temp.check_true((SELECT count(*)=10 FROM information_schema.columns WHERE table_schema=current_schema() AND column_name='updated_at'),'10 полей updated_at');
 PERFORM pg_temp.check_true((SELECT count(*)=18 FROM information_schema.columns WHERE table_schema=current_schema() AND column_default LIKE 'nextval(%'),'18 последовательностей serial');
 PERFORM pg_temp.check_true((SELECT count(*)=17 FROM public_map),'На карте 17 районов');
 PERFORM pg_temp.check_true((SELECT count(DISTINCT district_id)=17 FROM warehouse WHERE NOT is_central),'В каждом районе есть склад для доставки');
 PERFORM pg_temp.check_true((SELECT count(DISTINCT district_id)=17 FROM assessment),'У каждого района есть оценка врача');
 PERFORM pg_temp.check_true((SELECT count(*)=2 FROM warehouse WHERE district_id=d1),'Несколько складов в районе');
 INSERT INTO warehouse(name,district_id) VALUES('Дополнительный тестовый склад',d1);
 PERFORM pg_temp.check_true((SELECT count(*)=3 FROM warehouse WHERE district_id=d1),'Третий склад в районе');
 PERFORM pg_temp.expect_failure(format('INSERT INTO warehouse(name,district_id,is_central) VALUES(%L,%s,true)','Второй центральный',d3),'23505','Единственный центральный склад');
 PERFORM pg_temp.expect_failure('INSERT INTO warehouse(name,district_id) VALUES(''Без района'',NULL)','23502','Район склада обязателен');
 PERFORM pg_temp.check_true((SELECT quantity=10 FROM stock WHERE warehouse_id=target AND resource_type_id=medicine),'Доставка на выбранный склад');
 PERFORM pg_temp.check_true(NOT EXISTS(SELECT 1 FROM stock WHERE warehouse_id=other_warehouse),'Другой склад района не получил груз');
 PERFORM pg_temp.check_true((SELECT quantity=90 FROM stock WHERE warehouse_id=central AND resource_type_id=medicine),'Остаток лекарств 90');
 PERFORM pg_temp.expect_failure(format('UPDATE warehouse SET district_id=%s WHERE warehouse_id=%s',d2,target),'P0001','Нельзя нарушить сохраненный маршрут');

 INSERT INTO resource_request(district_id,requester_id,reason,status)
 VALUES(d1,coordinator,'Проверка доставки','assigned') RETURNING request_id INTO req;
 PERFORM pg_temp.expect_failure(format('INSERT INTO courier_trip(kind,pickup_point,courier_id,coordinator_id,request_id,to_warehouse_id) VALUES(''district'',''Центральный склад'',%s,%s,%s,%s)',courier,coordinator,req,central),'P0001','Центральный склад не назначение района');
 PERFORM pg_temp.expect_failure(format('INSERT INTO courier_trip(kind,pickup_point,courier_id,coordinator_id,request_id,to_warehouse_id) VALUES(''district'',''Центральный склад'',%s,%s,%s,(SELECT warehouse_id FROM warehouse WHERE name=''Склад на площади Мост''))',courier,coordinator,req),'P0001','Склад чужого района');
 PERFORM pg_temp.expect_failure(format('INSERT INTO courier_trip(kind,pickup_point,courier_id,coordinator_id,request_id) VALUES(''district'',''Центральный склад'',%s,%s,%s)',courier,coordinator,req),'23514','Склад назначения обязателен');
 PERFORM pg_temp.expect_failure(format('INSERT INTO courier_trip(kind,courier_id,coordinator_id) VALUES(''station'',%s,%s)',courier,coordinator),'23502','pickup_point не NULL');
 PERFORM pg_temp.expect_failure(format('INSERT INTO courier_trip(kind,pickup_point,courier_id,coordinator_id) VALUES(''station'',''  '',%s,%s)',courier,coordinator),'23514','pickup_point не пуст');
 INSERT INTO courier_trip(kind,pickup_point,courier_id,coordinator_id,request_id,to_warehouse_id,status)
 VALUES('district','Центральный склад',courier,coordinator,req,target,'accepted') RETURNING trip_id INTO trip;
 PERFORM pg_temp.expect_failure(format('CALL dispatch_delivery(%s,%s)',trip,keeper),'P0001','Пустой груз');
 INSERT INTO request_item(request_id,resource_type_id,quantity) VALUES(req,medicine,1),(req,protection,999);
 INSERT INTO trip_item(trip_id,resource_type_id,planned_quantity) VALUES(trip,medicine,1),(trip,protection,999);
 SELECT quantity INTO before_balance FROM stock WHERE warehouse_id=central AND resource_type_id=medicine;
 PERFORM pg_temp.expect_failure(format('CALL dispatch_delivery(%s,%s)',trip,keeper),'P0001','Выдача сверх остатка');
 PERFORM pg_temp.check_true(NOT EXISTS(SELECT 1 FROM stock_movement WHERE trip_id=trip),'Выдача откатилась целиком');
 PERFORM pg_temp.check_true((SELECT quantity=before_balance FROM stock WHERE warehouse_id=central AND resource_type_id=medicine),'Первая позиция также откатилась');
 PERFORM pg_temp.check_true((SELECT status='accepted' FROM courier_trip WHERE trip_id=trip) AND (SELECT status='assigned' FROM resource_request WHERE request_id=req),'Статусы сохранились после отказа');
 UPDATE trip_item SET planned_quantity=998 WHERE trip_id=trip AND resource_type_id=protection;
 PERFORM pg_temp.expect_failure(format('CALL dispatch_delivery(%s,%s)',trip,keeper),'P0001','Груз не равен заявке');
 SELECT trip_id INTO trip FROM courier_trip WHERE kind='station' AND status='returned' ORDER BY trip_id LIMIT 1;
 PERFORM pg_temp.expect_failure(format('SELECT receive_resource(%s,%s,%s)',trip,medicine,keeper),'23505','Повторная приемка');
 PERFORM pg_temp.expect_failure(format('UPDATE trip_item SET planned_quantity=101 WHERE trip_id=%s AND resource_type_id=%s',trip,medicine),'P0001','Груз после проведения защищен');

 INSERT INTO courier_trip(kind,pickup_point,courier_id,coordinator_id,status,result)
 VALUES('abattoir','Тестовая бойня',courier,coordinator,'returned','Вернулся') RETURNING trip_id INTO trip;
 INSERT INTO trip_item(trip_id,resource_type_id,planned_quantity,actual_quantity) VALUES(trip,meat,30,30);
 INSERT INTO meat_batch(trip_id,resource_type_id,batch_number,quantity)
 VALUES(trip,meat,'TEST-PENDING',10) RETURNING batch_id INTO batch;
 PERFORM pg_temp.expect_failure(format('SELECT receive_resource(%s,%s,%s)',trip,meat,keeper),'P0001','Неполный набор партий');
 INSERT INTO meat_batch(trip_id,resource_type_id,batch_number,quantity,inspected_by,inspection_status,conclusion)
 VALUES(trip,meat,'TEST-REJECTED',20,doctor,'rejected','Не допущена');
 PERFORM pg_temp.expect_failure(format('SELECT receive_resource(%s,%s,%s)',trip,meat,keeper),'P0001','Непроверенная партия блокирует приемку');
 PERFORM pg_temp.expect_failure(format('UPDATE meat_batch SET inspection_status=''unknown'',inspected_by=%s,conclusion=''Тест'' WHERE batch_id=%s',doctor,batch),'23514','Только два значения inspection_status');
 PERFORM pg_temp.expect_failure(format('UPDATE meat_batch SET inspection_status=''approved'' WHERE batch_id=%s',batch),'23514','Решение, врач и заключение вместе');
 UPDATE meat_batch SET inspection_status='approved',inspected_by=doctor,conclusion='Допущена' WHERE batch_id=batch;
 PERFORM pg_temp.check_true((SELECT updated_at IS NOT NULL FROM meat_batch WHERE batch_id=batch),'Время проверки партии');
 PERFORM receive_resource(trip,meat,keeper);
 PERFORM pg_temp.check_true((SELECT quantity=10 FROM stock_movement WHERE trip_id=trip AND operation='receipt'),'Зачислено только допущенное мясо');
 PERFORM pg_temp.expect_failure(format('UPDATE meat_batch SET conclusion=''Исправлено'' WHERE batch_id=%s',batch),'P0001','Заключение партии защищено');

 SELECT updated_at INTO before_time FROM app_user WHERE user_id=resident;
 UPDATE app_user SET name=name||' тест' WHERE user_id=resident;
 PERFORM pg_temp.check_true((SELECT updated_at>before_time FROM app_user WHERE user_id=resident),'updated_at обновляется автоматически');
 PERFORM pg_temp.expect_failure(format('UPDATE app_user SET exit_allowed=true,permission_reason=NULL WHERE user_id=%s',resident),'23514','Для разрешения нужна причина');
 PERFORM pg_temp.check_true((SELECT exit_allowed FROM app_user WHERE user_id=resident),'Разрешение принадлежит жителю');
 SELECT relocation_id INTO move FROM relocation WHERE resident_id=resident AND status='planned';
 UPDATE app_user SET exit_allowed=false,permission_reason=NULL WHERE user_id=resident;
 PERFORM pg_temp.expect_failure(format('CALL complete_relocation(%s)',move),'P0001','Из карантина нельзя без разрешения');
 UPDATE app_user SET exit_allowed=true,permission_reason='Тестовый допуск' WHERE user_id=resident;
 PERFORM pg_temp.check_true((SELECT examined_at<clock_timestamp()-interval '24 hours' FROM medical_visit WHERE patient_id=resident AND status='completed' ORDER BY examined_at DESC LIMIT 1),'Осмотр старше суток для проверки');
 CALL complete_relocation(move);
 PERFORM pg_temp.check_true((SELECT district_id=d2 AND NOT exit_allowed AND permission_reason IS NULL FROM app_user WHERE user_id=resident),'Переезд и сброс разрешения');
 PERFORM pg_temp.check_true((SELECT status='completed' FROM relocation WHERE relocation_id=move),'Переселение завершено');
 PERFORM pg_temp.expect_failure(format('CALL complete_relocation(%s)',move),'P0002','Переселение нельзя завершить дважды');
 INSERT INTO relocation(resident_id,from_district_id,to_district_id,coordinator_id,reason)
 VALUES(resident,d2,d1,coordinator,'Небезопасное направление') RETURNING relocation_id INTO move;
 PERFORM pg_temp.expect_failure(format('CALL complete_relocation(%s)',move),'P0001','Небезопасный район назначения');
 PERFORM pg_temp.check_true((SELECT district_id=d2 FROM app_user WHERE user_id=resident),'Отказ не изменил район');
 INSERT INTO app_user(login,password_hash,name,role,district_id) VALUES('permit-test','test','Тест','resident',d1) RETURNING user_id INTO a;
 UPDATE app_user SET exit_allowed=true,permission_reason='Разрешение без переселения' WHERE user_id=a;
 PERFORM pg_temp.check_true((SELECT exit_allowed FROM app_user WHERE user_id=a) AND NOT EXISTS(SELECT 1 FROM relocation WHERE resident_id=a),'Разрешение без заявки');

 INSERT INTO resource_type(name,unit) VALUES('Новый препарат','упаковка') RETURNING resource_type_id INTO new_resource;
 PERFORM pg_temp.check_true(NOT EXISTS(SELECT 1 FROM stock WHERE resource_type_id=new_resource),'Новый ресурс без изменения DDL и без начального остатка');
 SELECT visit_id INTO visit FROM medical_visit WHERE patient_id=resident AND status='completed' LIMIT 1;
 PERFORM pg_temp.expect_failure(format('UPDATE medical_visit SET prescription=''Новое назначение'' WHERE visit_id=%s',visit),'P0001','Завершенный осмотр защищен');
 PERFORM pg_temp.check_true(EXISTS(SELECT 1 FROM notification WHERE visit_id=visit AND user_id=resident),'Уведомление об осмотре');
 PERFORM pg_temp.expect_failure(format('INSERT INTO notification(user_id,message) VALUES(%s,''Тест'')',resident),'23514','У уведомления ровно один источник');
 PERFORM pg_temp.check_true(EXISTS(SELECT FROM app_user WHERE login='admin' AND role='admin'),'Учетная запись администратора');
 PERFORM pg_temp.expect_failure(format('UPDATE app_user SET role=''unknown'' WHERE user_id=%s',resident),'23514','Неизвестная роль');
 INSERT INTO expedition(district_id,requester_id,goal,status)
 VALUES(d1,doctor,'Оценить район','requested') RETURNING expedition_id INTO expedition_key;
 PERFORM pg_temp.expect_failure(format('UPDATE expedition SET status=''planned'' WHERE expedition_id=%s',expedition_key),'23514','Нужны координатор и ответственный');
 PERFORM pg_temp.expect_failure(format('UPDATE expedition SET requester_id=NULL WHERE expedition_id=%s',expedition_key),'23514','Нужен автор запроса');
 UPDATE expedition SET coordinator_id=coordinator,responsible_id=doctor,status='planned' WHERE expedition_id=expedition_key;
 PERFORM pg_temp.check_true((SELECT requester_id=doctor FROM expedition WHERE expedition_id=expedition_key),'Запрос сохранил автора');

 INSERT INTO expedition(district_id,coordinator_id,responsible_id,goal,status)
 VALUES(d1,coordinator,doctor,'Без находок','in_progress') RETURNING expedition_id INTO expedition_key;
 PERFORM pg_temp.expect_failure(format('CALL finish_expedition(%s,'' '',ARRAY[]::text[])',expedition_key),'23514','Отчет экспедиции обязателен');
 PERFORM pg_temp.check_true((SELECT status='in_progress' FROM expedition WHERE expedition_id=expedition_key),'Ошибка завершения экспедиции откатилась');
 CALL finish_expedition(expedition_key,'Образцы не найдены',ARRAY[]::text[]);
 PERFORM pg_temp.check_true((SELECT status='completed' FROM expedition WHERE expedition_id=expedition_key) AND NOT EXISTS(SELECT 1 FROM sample WHERE expedition_id=expedition_key),'Экспедиция без образцов допустима');
 SELECT sample_id INTO sample_key FROM experiment LIMIT 1;
 PERFORM pg_temp.expect_failure(format('INSERT INTO experiment(sample_id,doctor_id,goal) VALUES(%s,%s,''Повтор'')',sample_key,doctor),'23505','Один эксперимент на образец');
 PERFORM pg_temp.expect_failure('UPDATE experiment SET conclusion=''Исправлено''','P0001','Результат эксперимента защищен');
 PERFORM pg_temp.expect_failure('UPDATE assessment SET reason=''Исправлено''','P0001','Оценки неизменяемы');
 PERFORM pg_temp.check_true(EXISTS(SELECT 1 FROM audit_log WHERE table_name='relocation' AND operation='FINISH'),'Аудит критической операции');
 PERFORM pg_temp.check_true((SELECT quarantine FROM public_map WHERE district_id=d1),'Публичная карта карантина');
END $$;

SELECT current_setting('pathologic.check_count')::int AS passed_checks;
ROLLBACK;
SELECT 'Проверки пройдены, тестовые изменения отменены' AS result;
