CREATE FUNCTION change_quarantine(p_district int, p_assessment int, p_action text,
 p_text text, p_reason text, p_author int) RETURNS int LANGUAGE plpgsql AS $$
DECLARE a assessment; q int; v int;
BEGIN
 PERFORM 1 FROM district WHERE district_id = p_district FOR UPDATE;
 SELECT * INTO STRICT a FROM assessment WHERE district_id = p_district
 ORDER BY created_at DESC, assessment_id DESC LIMIT 1;
 IF a.assessment_id IS DISTINCT FROM p_assessment OR (a.recommendation = 'clear') <> (p_action = 'close')
 THEN RAISE EXCEPTION 'Нужна актуальная рекомендация врача'; END IF;

 IF p_action = 'create' THEN
  INSERT INTO quarantine_order(district_id) VALUES(p_district) RETURNING order_id INTO q;
 ELSE
  SELECT order_id INTO STRICT q FROM quarantine_order WHERE district_id = p_district AND status = 'active';
 END IF;
 INSERT INTO order_version(order_id, number, assessment_id, author_id, action, restrictions, reason)
 SELECT q, coalesce(max(number), 0) + 1, p_assessment, p_author, p_action, p_text, p_reason
 FROM order_version WHERE order_id = q RETURNING version_id INTO v;
 IF p_action = 'close' THEN UPDATE quarantine_order SET status = 'closed' WHERE order_id = q; END IF;
 RETURN v;
END $$;

CREATE PROCEDURE dispatch_delivery(p_trip int, p_author int) LANGUAGE plpgsql AS $$
DECLARE req int;
BEGIN
 SELECT request_id INTO STRICT req FROM courier_trip
 WHERE trip_id = p_trip AND kind = 'district' AND status = 'accepted' FOR UPDATE;
 PERFORM 1 FROM resource_request WHERE request_id = req AND status = 'assigned' FOR UPDATE;
 IF NOT FOUND THEN RAISE EXCEPTION 'Заявка не готова к отправлению'; END IF;

 IF EXISTS (
  SELECT 1 FROM (SELECT * FROM request_item WHERE request_id = req) r
  FULL JOIN (SELECT * FROM trip_item WHERE trip_id = p_trip) i USING (resource_id)
  WHERE r.quantity IS DISTINCT FROM i.planned_quantity
 ) THEN RAISE EXCEPTION 'Груз не соответствует заявке'; END IF;
 INSERT INTO stock_movement(warehouse_id, trip_id, resource_id, operation, quantity, author_id)
 SELECT w.warehouse_id, p_trip, i.resource_id, 'dispatch', -i.planned_quantity, p_author
 FROM trip_item i CROSS JOIN warehouse w WHERE i.trip_id = p_trip AND w.district_id IS NULL
 ORDER BY i.resource_id;
 IF NOT FOUND THEN RAISE EXCEPTION 'Нет груза или центрального склада'; END IF;
 UPDATE courier_trip SET status = 'in_transit' WHERE trip_id = p_trip;
 UPDATE resource_request SET status = 'in_transit' WHERE request_id = req;
END $$;

CREATE PROCEDURE finish_trip(p_trip int, p_confirmation text, p_author int) LANGUAGE plpgsql AS $$
DECLARE t courier_trip;
BEGIN
 SELECT * INTO STRICT t FROM courier_trip WHERE trip_id = p_trip AND status = 'in_transit' FOR UPDATE;
 IF t.kind = 'district' THEN
  INSERT INTO stock_movement(warehouse_id, trip_id, resource_id, operation, quantity, author_id)
  SELECT w.warehouse_id, p_trip, m.resource_id, 'delivery', -m.quantity, p_author
  FROM stock_movement m JOIN resource_request r ON r.request_id = t.request_id
  JOIN warehouse w ON w.district_id = r.district_id
  WHERE m.trip_id = p_trip AND m.operation = 'dispatch';
  IF NOT FOUND THEN RAISE EXCEPTION 'Нет переданного груза или склада района'; END IF;
  UPDATE resource_request SET status = 'delivered' WHERE request_id = t.request_id;
  UPDATE courier_trip SET status = 'delivered', result = p_confirmation WHERE trip_id = p_trip;
 ELSE
  IF NOT EXISTS (SELECT 1 FROM trip_item WHERE trip_id = p_trip)
   OR EXISTS (SELECT 1 FROM trip_item WHERE trip_id = p_trip AND actual_quantity IS NULL)
  THEN RAISE EXCEPTION 'Полученный груз не указан'; END IF;
  UPDATE courier_trip SET status = 'returned', result = p_confirmation WHERE trip_id = p_trip;
 END IF;
END $$;

CREATE FUNCTION receive_resource(p_trip int, p_resource int, p_author int) RETURNS int LANGUAGE plpgsql AS $$
DECLARE source text; received numeric; accepted numeric; movement int;
BEGIN
 SELECT kind INTO STRICT source FROM courier_trip
 WHERE trip_id = p_trip AND kind <> 'district' AND status = 'returned' FOR UPDATE;
 SELECT i.actual_quantity INTO STRICT received
 FROM trip_item i JOIN resource r USING (resource_id)
 WHERE i.trip_id = p_trip AND r.resource_id = p_resource AND (source = 'abattoir') = r.is_meat;

 accepted := received;
 IF source = 'abattoir' THEN
  SELECT sum(quantity) FILTER (WHERE inspection_status = 'approved') INTO accepted FROM meat_batch
  WHERE trip_id = p_trip AND resource_id = p_resource
  HAVING sum(quantity) = received AND count(*) = count(inspection_status);
  IF NOT FOUND THEN RAISE EXCEPTION 'Все партии должны быть учтены и проверены'; END IF;
 END IF;
 IF coalesce(accepted, 0) <= 0 THEN RAISE EXCEPTION 'Нет ресурсов для приемки'; END IF;
 INSERT INTO stock_movement(warehouse_id, trip_id, resource_id, operation, quantity, author_id)
 SELECT warehouse_id, p_trip, p_resource, 'receipt', accepted, p_author FROM warehouse WHERE district_id IS NULL
 RETURNING movement_id INTO STRICT movement;
 RETURN movement;
END $$;

CREATE PROCEDURE finish_expedition(p_expedition int, p_report text, p_labels text[]) LANGUAGE plpgsql AS $$
BEGIN
 UPDATE expedition SET status = 'completed', report = p_report WHERE expedition_id = p_expedition AND status = 'in_progress';
 IF NOT FOUND THEN RAISE EXCEPTION 'Экспедиция еще не отправлена или уже завершена'; END IF;
 INSERT INTO sample(expedition_id, label) SELECT p_expedition, unnest(p_labels);
END $$;

CREATE PROCEDURE complete_relocation(p_relocation int) LANGUAGE plpgsql AS $$
DECLARE r relocation; health text;
BEGIN
 SELECT * INTO STRICT r FROM relocation WHERE relocation_id = p_relocation AND status = 'planned' FOR UPDATE;
 PERFORM 1 FROM app_user WHERE user_id = r.resident_id AND district_id = r.from_district_id FOR UPDATE;
 IF NOT FOUND THEN RAISE EXCEPTION 'Исходный район уже изменился'; END IF;
 PERFORM 1 FROM district WHERE district_id IN (r.from_district_id, r.to_district_id) ORDER BY district_id FOR UPDATE;
 SELECT health_state INTO health FROM medical_visit WHERE patient_id = r.resident_id AND status = 'completed'
 ORDER BY examined_at DESC, visit_id DESC LIMIT 1;
 IF health IS DISTINCT FROM 'healthy'
  OR (SELECT state FROM assessment WHERE district_id = r.to_district_id
      ORDER BY created_at DESC, assessment_id DESC LIMIT 1) IS DISTINCT FROM 'safe'
  OR EXISTS (SELECT 1 FROM quarantine_order WHERE district_id = r.to_district_id AND status = 'active')
 THEN RAISE EXCEPTION 'Последний осмотр не подтверждает здоровье или район назначения небезопасен'; END IF;
 IF EXISTS (SELECT 1 FROM quarantine_order WHERE district_id = r.from_district_id AND status = 'active')
  AND nullif(btrim(r.exit_permission), '') IS NULL THEN RAISE EXCEPTION 'Нужно разрешение на выход из карантина'; END IF;
 UPDATE app_user SET district_id = r.to_district_id WHERE user_id = r.resident_id;
 UPDATE relocation SET status = 'completed' WHERE relocation_id = p_relocation;
END $$;

CREATE VIEW public_map AS
 SELECT d.district_id, d.name, o.order_id IS NOT NULL AS quarantine,
  (SELECT restrictions FROM order_version WHERE order_id = o.order_id ORDER BY number DESC LIMIT 1) AS restrictions
 FROM district d LEFT JOIN quarantine_order o ON o.district_id = d.district_id AND o.status = 'active';
