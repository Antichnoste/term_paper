\set ON_ERROR_STOP on
BEGIN;

DO $$
DECLARE req int; trip int;
BEGIN
 BEGIN
  PERFORM receive_resource(2, 1, 3);
  RAISE EXCEPTION 'Повторная приемка не заблокирована';
 EXCEPTION WHEN unique_violation THEN
  RAISE NOTICE 'Повторная приемка отклонена';
 END;

 BEGIN
  UPDATE medical_visit SET prescription = 'Новое назначение' WHERE visit_id = 1;
  RAISE EXCEPTION 'Результат осмотра изменился';
 EXCEPTION WHEN raise_exception THEN
  IF SQLERRM <> 'Запись истории не изменяется и не удаляется' THEN RAISE; END IF;
  RAISE NOTICE 'Завершенный осмотр защищен';
 END;

 INSERT INTO resource_request(district_id, requester_id, reason, status)
 VALUES (1, 1, 'Проверка остатка', 'assigned') RETURNING request_id INTO req;
 INSERT INTO request_item VALUES (req, 2, 1), (req, 3, 999);
 INSERT INTO courier_trip(kind, destination, pickup_point, courier_id, coordinator_id, request_id, status)
 VALUES ('district', 'Кожевенный', 'Центральный склад', 4, 1, req, 'accepted') RETURNING trip_id INTO trip;
 INSERT INTO trip_item(trip_id, resource_id, planned_quantity) VALUES (trip, 2, 1), (trip, 3, 999);
 BEGIN
  CALL dispatch_delivery(trip, 3);
  RAISE EXCEPTION 'Выдача сверх остатка прошла';
 EXCEPTION WHEN raise_exception THEN
  IF SQLERRM <> 'Недостаточно ресурса' THEN RAISE; END IF;
  RAISE NOTICE 'Выдача сверх остатка отклонена';
 END;
 IF EXISTS (SELECT 1 FROM stock_movement WHERE trip_id = trip)
  OR (SELECT status FROM courier_trip WHERE trip_id = trip) <> 'accepted'
  OR (SELECT status FROM resource_request WHERE request_id = req) <> 'assigned'
 THEN RAISE EXCEPTION 'Выдача откатилась не полностью'; END IF;

 CALL complete_relocation(1);
 IF (SELECT district_id FROM app_user WHERE user_id = 5) IS DISTINCT FROM 2
 THEN RAISE EXCEPTION 'Район жителя не изменился'; END IF;
END $$;

ROLLBACK;
SELECT 'Проверки пройдены' AS result;
