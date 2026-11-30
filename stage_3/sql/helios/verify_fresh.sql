\set ON_ERROR_STOP on
SET search_path TO s466113, public;
BEGIN;
-- Схема соответствует даталогической модели отчёта.

CREATE TABLE pathologic_verify_district (
 district_id serial PRIMARY KEY,
 name text NOT NULL UNIQUE
);

CREATE TABLE pathologic_verify_app_user (
 user_id serial PRIMARY KEY,
 login text NOT NULL UNIQUE,
 password_hash text NOT NULL,
 name text NOT NULL,
 role text NOT NULL,
 district_id int NOT NULL REFERENCES pathologic_verify_district,
 exit_allowed boolean NOT NULL DEFAULT false,
 permission_reason text,
 updated_at timestamptz NOT NULL DEFAULT clock_timestamp(),
 CHECK (role IN ('resident','coordinator','doctor','storekeeper','courier')),
 CHECK ((exit_allowed AND nullif(btrim(permission_reason),'') IS NOT NULL) OR (NOT exit_allowed AND permission_reason IS NULL))
);

CREATE TABLE pathologic_verify_assessment (
 assessment_id serial PRIMARY KEY,
 district_id int NOT NULL REFERENCES pathologic_verify_district,
 doctor_id int NOT NULL REFERENCES pathologic_verify_app_user,
 state text NOT NULL,
 recommendation text NOT NULL,
 reason text NOT NULL,
 created_at timestamptz NOT NULL DEFAULT clock_timestamp(),
 CHECK (state IN ('safe','infected','recovering')),
 CHECK (recommendation IN ('quarantine','clear')),
 CHECK (btrim(reason)<>'')
);

CREATE TABLE pathologic_verify_quarantine_order (
 order_id serial PRIMARY KEY,
 district_id int NOT NULL REFERENCES pathologic_verify_district,
 status text NOT NULL DEFAULT 'active',
 updated_at timestamptz NOT NULL DEFAULT clock_timestamp(),
 CHECK (status IN ('active','closed'))
);

CREATE TABLE pathologic_verify_order_version (
 version_id serial PRIMARY KEY,
 order_id int NOT NULL REFERENCES pathologic_verify_quarantine_order,
 number int NOT NULL,
 assessment_id int NOT NULL UNIQUE REFERENCES pathologic_verify_assessment,
 author_id int NOT NULL REFERENCES pathologic_verify_app_user,
 action text NOT NULL,
 restrictions text NOT NULL,
 reason text NOT NULL,
 created_at timestamptz NOT NULL DEFAULT clock_timestamp(),
 UNIQUE(order_id,number),
 CHECK (number>0),
 CHECK (action IN ('create','change','close')),
 CHECK (btrim(restrictions)<>''),
 CHECK (btrim(reason)<>'')
);

CREATE TABLE pathologic_verify_resource_type (
 resource_type_id serial PRIMARY KEY,
 name text NOT NULL UNIQUE,
 unit text NOT NULL,
 is_meat boolean NOT NULL DEFAULT false
);

CREATE TABLE pathologic_verify_warehouse (
 warehouse_id serial PRIMARY KEY,
 name text NOT NULL UNIQUE,
 district_id int NOT NULL REFERENCES pathologic_verify_district,
 is_central boolean NOT NULL DEFAULT false
);

CREATE TABLE pathologic_verify_resource_request (
 request_id serial PRIMARY KEY,
 district_id int NOT NULL REFERENCES pathologic_verify_district,
 requester_id int NOT NULL REFERENCES pathologic_verify_app_user,
 reason text NOT NULL,
 status text NOT NULL DEFAULT 'new',
 rejection_reason text,
 created_at timestamptz NOT NULL DEFAULT clock_timestamp(),
 updated_at timestamptz NOT NULL DEFAULT clock_timestamp(),
 CHECK (btrim(reason)<>''),
 CHECK (status IN ('new','assigned','in_transit','delivered','rejected')),
 CHECK (status<>'rejected' OR nullif(btrim(rejection_reason),'') IS NOT NULL)
);

CREATE TABLE pathologic_verify_request_item (
 request_id int NOT NULL REFERENCES pathologic_verify_resource_request,
 resource_type_id int NOT NULL REFERENCES pathologic_verify_resource_type,
 quantity numeric(12,3) NOT NULL,
 PRIMARY KEY(request_id,resource_type_id),
 CHECK (quantity>0)
);

CREATE TABLE pathologic_verify_courier_trip (
 trip_id serial PRIMARY KEY,
 kind text NOT NULL,
 pickup_point text NOT NULL,
 courier_id int NOT NULL REFERENCES pathologic_verify_app_user,
 coordinator_id int NOT NULL REFERENCES pathologic_verify_app_user,
 request_id int REFERENCES pathologic_verify_resource_request,
 to_warehouse_id int REFERENCES pathologic_verify_warehouse,
 status text NOT NULL DEFAULT 'planned',
 result text,
 created_at timestamptz NOT NULL DEFAULT clock_timestamp(),
 updated_at timestamptz NOT NULL DEFAULT clock_timestamp(),
 CHECK (kind IN ('station','abattoir','district')),
 CHECK (btrim(pickup_point)<>''),
 CHECK (status IN ('planned','accepted','in_transit','returned','delivered','cancelled','lost')),
 CHECK ((kind='district' AND request_id IS NOT NULL AND to_warehouse_id IS NOT NULL) OR (kind<>'district' AND request_id IS NULL AND to_warehouse_id IS NULL)),
 CHECK (status<>'returned' OR kind<>'district'),
 CHECK (status<>'delivered' OR kind='district'),
 CHECK (status NOT IN ('returned','delivered','cancelled','lost') OR nullif(btrim(result),'') IS NOT NULL)
);

CREATE TABLE pathologic_verify_trip_item (
 trip_id int NOT NULL REFERENCES pathologic_verify_courier_trip,
 resource_type_id int NOT NULL REFERENCES pathologic_verify_resource_type,
 planned_quantity numeric(12,3) NOT NULL,
 actual_quantity numeric(12,3),
 updated_at timestamptz NOT NULL DEFAULT clock_timestamp(),
 PRIMARY KEY(trip_id,resource_type_id),
 CHECK (planned_quantity>0),
 CHECK (actual_quantity>=0)
);

CREATE TABLE pathologic_verify_meat_batch (
 batch_id serial PRIMARY KEY,
 trip_id int NOT NULL,
 resource_type_id int NOT NULL,
 batch_number text NOT NULL UNIQUE,
 quantity numeric(12,3) NOT NULL,
 inspected_by int REFERENCES pathologic_verify_app_user,
 inspection_status text,
 conclusion text,
 updated_at timestamptz NOT NULL DEFAULT clock_timestamp(),
 FOREIGN KEY(trip_id,resource_type_id) REFERENCES pathologic_verify_trip_item(trip_id,resource_type_id),
 CHECK (btrim(batch_number)<>''),
 CHECK (quantity>0),
 CHECK (inspection_status IN ('approved','rejected')),
 CHECK ((inspected_by IS NULL AND inspection_status IS NULL AND conclusion IS NULL) OR (inspected_by IS NOT NULL AND inspection_status IS NOT NULL AND nullif(btrim(conclusion),'') IS NOT NULL))
);

CREATE TABLE pathologic_verify_stock_movement (
 movement_id serial PRIMARY KEY,
 warehouse_id int NOT NULL REFERENCES pathologic_verify_warehouse,
 trip_id int NOT NULL,
 resource_type_id int NOT NULL,
 operation text NOT NULL,
 quantity numeric(12,3) NOT NULL,
 author_id int NOT NULL REFERENCES pathologic_verify_app_user,
 created_at timestamptz NOT NULL DEFAULT clock_timestamp(),
 FOREIGN KEY(trip_id,resource_type_id) REFERENCES pathologic_verify_trip_item(trip_id,resource_type_id),
 UNIQUE(trip_id,resource_type_id,operation),
 CHECK (operation IN ('receipt','dispatch','delivery')),
 CHECK ((operation='dispatch' AND quantity<0) OR (operation IN ('receipt','delivery') AND quantity>0))
);

CREATE TABLE pathologic_verify_medical_visit (
 visit_id serial PRIMARY KEY,
 patient_id int NOT NULL REFERENCES pathologic_verify_app_user,
 doctor_id int NOT NULL REFERENCES pathologic_verify_app_user,
 scheduled_at timestamptz NOT NULL,
 status text NOT NULL DEFAULT 'scheduled',
 symptoms text,
 health_state text,
 prescription text,
 examined_at timestamptz,
 updated_at timestamptz NOT NULL DEFAULT clock_timestamp(),
 CHECK (status IN ('scheduled','completed','cancelled')),
 CHECK (health_state IN ('healthy','suspected','ill')),
 CHECK ((status='completed' AND symptoms IS NOT NULL AND health_state IS NOT NULL AND nullif(btrim(prescription),'') IS NOT NULL AND examined_at IS NOT NULL) OR (status<>'completed' AND symptoms IS NULL AND health_state IS NULL AND prescription IS NULL AND examined_at IS NULL))
);

CREATE TABLE pathologic_verify_notification (
 notification_id serial PRIMARY KEY,
 user_id int NOT NULL REFERENCES pathologic_verify_app_user,
 version_id int REFERENCES pathologic_verify_order_version,
 visit_id int REFERENCES pathologic_verify_medical_visit,
 message text NOT NULL,
 created_at timestamptz NOT NULL DEFAULT clock_timestamp(),
 read_at timestamptz,
 CHECK ((version_id IS NOT NULL)<>(visit_id IS NOT NULL))
);

CREATE TABLE pathologic_verify_expedition (
 expedition_id serial PRIMARY KEY,
 district_id int NOT NULL REFERENCES pathologic_verify_district,
 coordinator_id int NOT NULL REFERENCES pathologic_verify_app_user,
 responsible_id int NOT NULL REFERENCES pathologic_verify_app_user,
 goal text NOT NULL,
 status text NOT NULL DEFAULT 'planned',
 report text,
 updated_at timestamptz NOT NULL DEFAULT clock_timestamp(),
 CHECK (btrim(goal)<>''),
 CHECK (status IN ('planned','in_progress','completed','cancelled')),
 CHECK (status<>'completed' OR nullif(btrim(report),'') IS NOT NULL)
);

CREATE TABLE pathologic_verify_sample (
 sample_id serial PRIMARY KEY,
 expedition_id int NOT NULL REFERENCES pathologic_verify_expedition,
 label text NOT NULL,
 UNIQUE(expedition_id,label),
 CHECK (btrim(label)<>'')
);

CREATE TABLE pathologic_verify_experiment (
 experiment_id serial PRIMARY KEY,
 sample_id int NOT NULL UNIQUE REFERENCES pathologic_verify_sample,
 doctor_id int NOT NULL REFERENCES pathologic_verify_app_user,
 goal text NOT NULL,
 result text,
 conclusion text,
 updated_at timestamptz NOT NULL DEFAULT clock_timestamp(),
 CHECK (btrim(goal)<>''),
 CHECK (result IN ('positive','negative','uncertain')),
 CHECK ((result IS NULL AND conclusion IS NULL) OR (result IS NOT NULL AND nullif(btrim(conclusion),'') IS NOT NULL))
);

CREATE TABLE pathologic_verify_relocation (
 relocation_id serial PRIMARY KEY,
 resident_id int NOT NULL REFERENCES pathologic_verify_app_user,
 from_district_id int NOT NULL REFERENCES pathologic_verify_district,
 to_district_id int NOT NULL REFERENCES pathologic_verify_district,
 coordinator_id int NOT NULL REFERENCES pathologic_verify_app_user,
 reason text NOT NULL,
 status text NOT NULL DEFAULT 'planned',
 result_reason text,
 updated_at timestamptz NOT NULL DEFAULT clock_timestamp(),
 CHECK (from_district_id<>to_district_id),
 CHECK (btrim(reason)<>''),
 CHECK (status IN ('planned','completed','cancelled')),
 CHECK (status<>'cancelled' OR nullif(btrim(result_reason),'') IS NOT NULL)
);

CREATE TABLE pathologic_verify_audit_log (
 log_id serial PRIMARY KEY,
 user_id int NOT NULL REFERENCES pathologic_verify_app_user,
 table_name text NOT NULL,
 operation text NOT NULL,
 record_key text NOT NULL,
 created_at timestamptz NOT NULL DEFAULT clock_timestamp()
);

CREATE UNIQUE INDEX pathologic_verify_one_active_order ON pathologic_verify_quarantine_order(district_id) WHERE status='active';
CREATE UNIQUE INDEX pathologic_verify_one_central_warehouse ON pathologic_verify_warehouse(is_central) WHERE is_central;
CREATE UNIQUE INDEX pathologic_verify_one_request_trip ON pathologic_verify_courier_trip(request_id) WHERE status NOT IN ('cancelled','lost');
CREATE UNIQUE INDEX pathologic_verify_one_doctor_slot ON pathologic_verify_medical_visit(doctor_id,scheduled_at) WHERE status='scheduled';
CREATE UNIQUE INDEX pathologic_verify_one_patient_slot ON pathologic_verify_medical_visit(patient_id,scheduled_at) WHERE status='scheduled';
CREATE UNIQUE INDEX pathologic_verify_one_relocation ON pathologic_verify_relocation(resident_id) WHERE status='planned';

CREATE VIEW pathologic_verify_stock AS
 SELECT warehouse_id,resource_type_id,sum(quantity) AS quantity
 FROM pathologic_verify_stock_movement GROUP BY warehouse_id,resource_type_id;

CREATE FUNCTION pathologic_verify_immutable() RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN
 RAISE EXCEPTION 'Запись истории не изменяется и не удаляется';
END $$;

CREATE TRIGGER pathologic_verify_keep_history BEFORE UPDATE OR DELETE ON pathologic_verify_assessment FOR EACH ROW EXECUTE FUNCTION pathologic_verify_immutable();
CREATE TRIGGER pathologic_verify_keep_history BEFORE UPDATE OR DELETE ON pathologic_verify_order_version FOR EACH ROW EXECUTE FUNCTION pathologic_verify_immutable();
CREATE TRIGGER pathologic_verify_keep_history BEFORE UPDATE OR DELETE ON pathologic_verify_stock_movement FOR EACH ROW EXECUTE FUNCTION pathologic_verify_immutable();
CREATE TRIGGER pathologic_verify_keep_history BEFORE UPDATE OR DELETE ON pathologic_verify_sample FOR EACH ROW EXECUTE FUNCTION pathologic_verify_immutable();
CREATE TRIGGER pathologic_verify_keep_history BEFORE UPDATE OR DELETE ON pathologic_verify_audit_log FOR EACH ROW EXECUTE FUNCTION pathologic_verify_immutable();
CREATE TRIGGER pathologic_verify_keep_result BEFORE UPDATE OR DELETE ON pathologic_verify_medical_visit FOR EACH ROW WHEN (OLD.status='completed') EXECUTE FUNCTION pathologic_verify_immutable();
CREATE TRIGGER pathologic_verify_keep_result BEFORE UPDATE OR DELETE ON pathologic_verify_experiment FOR EACH ROW WHEN (OLD.result IS NOT NULL) EXECUTE FUNCTION pathologic_verify_immutable();
CREATE TRIGGER pathologic_verify_keep_result BEFORE UPDATE OR DELETE ON pathologic_verify_meat_batch FOR EACH ROW WHEN (OLD.inspection_status IS NOT NULL) EXECUTE FUNCTION pathologic_verify_immutable();

CREATE FUNCTION pathologic_verify_touch_updated_at() RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN
 NEW.updated_at := clock_timestamp();
 RETURN NEW;
END $$;

CREATE TRIGGER pathologic_verify_touch_updated BEFORE UPDATE ON pathologic_verify_app_user FOR EACH ROW EXECUTE FUNCTION pathologic_verify_touch_updated_at();
CREATE TRIGGER pathologic_verify_touch_updated BEFORE UPDATE ON pathologic_verify_quarantine_order FOR EACH ROW EXECUTE FUNCTION pathologic_verify_touch_updated_at();
CREATE TRIGGER pathologic_verify_touch_updated BEFORE UPDATE ON pathologic_verify_resource_request FOR EACH ROW EXECUTE FUNCTION pathologic_verify_touch_updated_at();
CREATE TRIGGER pathologic_verify_touch_updated BEFORE UPDATE ON pathologic_verify_courier_trip FOR EACH ROW EXECUTE FUNCTION pathologic_verify_touch_updated_at();
CREATE TRIGGER pathologic_verify_touch_updated BEFORE UPDATE ON pathologic_verify_trip_item FOR EACH ROW EXECUTE FUNCTION pathologic_verify_touch_updated_at();
CREATE TRIGGER pathologic_verify_touch_updated BEFORE UPDATE ON pathologic_verify_meat_batch FOR EACH ROW EXECUTE FUNCTION pathologic_verify_touch_updated_at();
CREATE TRIGGER pathologic_verify_touch_updated BEFORE UPDATE ON pathologic_verify_medical_visit FOR EACH ROW EXECUTE FUNCTION pathologic_verify_touch_updated_at();
CREATE TRIGGER pathologic_verify_touch_updated BEFORE UPDATE ON pathologic_verify_expedition FOR EACH ROW EXECUTE FUNCTION pathologic_verify_touch_updated_at();
CREATE TRIGGER pathologic_verify_touch_updated BEFORE UPDATE ON pathologic_verify_experiment FOR EACH ROW EXECUTE FUNCTION pathologic_verify_touch_updated_at();
CREATE TRIGGER pathologic_verify_touch_updated BEFORE UPDATE ON pathologic_verify_relocation FOR EACH ROW EXECUTE FUNCTION pathologic_verify_touch_updated_at();

CREATE FUNCTION pathologic_verify_reset_exit_permission() RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN
 IF NEW.district_id IS DISTINCT FROM OLD.district_id THEN
  NEW.exit_allowed := false;
  NEW.permission_reason := NULL;
 END IF;
 RETURN NEW;
END $$;
CREATE TRIGGER pathologic_verify_reset_permission BEFORE UPDATE OF district_id ON pathologic_verify_app_user FOR EACH ROW EXECUTE FUNCTION pathologic_verify_reset_exit_permission();

CREATE FUNCTION pathologic_verify_trip_route_guard() RETURNS trigger LANGUAGE plpgsql AS $$
DECLARE target pathologic_verify_warehouse; request_district int;
BEGIN
 IF NEW.kind='district' AND NEW.request_id IS NOT NULL AND NEW.to_warehouse_id IS NOT NULL THEN
  SELECT * INTO STRICT target FROM pathologic_verify_warehouse WHERE warehouse_id=NEW.to_warehouse_id FOR SHARE;
  SELECT district_id INTO STRICT request_district FROM pathologic_verify_resource_request WHERE request_id=NEW.request_id;
  IF target.is_central OR target.district_id<>request_district THEN
   RAISE EXCEPTION 'Нужен нецентральный склад района заявки';
  END IF;
 END IF;
 IF TG_OP='UPDATE' AND NEW.kind IS DISTINCT FROM OLD.kind AND EXISTS (
  SELECT 1 FROM pathologic_verify_trip_item i JOIN pathologic_verify_resource_type r USING(resource_type_id)
  WHERE i.trip_id=OLD.trip_id AND NEW.kind<>'district' AND (NEW.kind='abattoir')<>r.is_meat
 ) THEN RAISE EXCEPTION 'Вид рейса не соответствует грузу'; END IF;
 RETURN NEW;
END $$;
CREATE TRIGGER pathologic_verify_check_trip_route BEFORE INSERT OR UPDATE ON pathologic_verify_courier_trip FOR EACH ROW EXECUTE FUNCTION pathologic_verify_trip_route_guard();

CREATE FUNCTION pathologic_verify_warehouse_route_guard() RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN
 IF EXISTS (
  SELECT 1 FROM pathologic_verify_courier_trip t JOIN pathologic_verify_resource_request r USING(request_id)
  WHERE t.to_warehouse_id=OLD.warehouse_id AND (NEW.is_central OR NEW.district_id<>r.district_id)
 ) THEN RAISE EXCEPTION 'Изменение склада нарушает маршрут рейса'; END IF;
 RETURN NEW;
END $$;
CREATE TRIGGER pathologic_verify_check_warehouse_route BEFORE UPDATE OF district_id,is_central ON pathologic_verify_warehouse FOR EACH ROW EXECUTE FUNCTION pathologic_verify_warehouse_route_guard();

CREATE FUNCTION pathologic_verify_trip_item_guard() RETURNS trigger LANGUAGE plpgsql AS $$
DECLARE trip_key int; t pathologic_verify_courier_trip; meat boolean;
BEGIN
 IF TG_OP<>'INSERT' AND EXISTS (
  SELECT 1 FROM pathologic_verify_stock_movement WHERE trip_id=OLD.trip_id AND resource_type_id=OLD.resource_type_id
 ) THEN RAISE EXCEPTION 'Проведенный груз не изменяется и не удаляется'; END IF;
 IF TG_OP='DELETE' THEN RETURN OLD; END IF;
 trip_key := NEW.trip_id;
 SELECT * INTO STRICT t FROM pathologic_verify_courier_trip WHERE trip_id=trip_key FOR UPDATE;
 SELECT is_meat INTO STRICT meat FROM pathologic_verify_resource_type WHERE resource_type_id=NEW.resource_type_id;
 IF t.kind<>'district' AND (t.kind='abattoir')<>meat THEN
  RAISE EXCEPTION 'Вид рейса не соответствует грузу';
 END IF;
 IF EXISTS (SELECT 1 FROM pathologic_verify_stock_movement WHERE trip_id=trip_key AND resource_type_id=NEW.resource_type_id)
 THEN RAISE EXCEPTION 'Проведенный груз не изменяется и не удаляется'; END IF;
 RETURN NEW;
END $$;
CREATE TRIGGER pathologic_verify_check_trip_item BEFORE INSERT OR UPDATE OR DELETE ON pathologic_verify_trip_item FOR EACH ROW EXECUTE FUNCTION pathologic_verify_trip_item_guard();

CREATE FUNCTION pathologic_verify_batch_guard() RETURNS trigger LANGUAGE plpgsql AS $$
DECLARE t pathologic_verify_courier_trip; received numeric;
BEGIN
 SELECT * INTO STRICT t FROM pathologic_verify_courier_trip WHERE trip_id=NEW.trip_id FOR UPDATE;
 SELECT actual_quantity INTO STRICT received FROM pathologic_verify_trip_item
 WHERE trip_id=NEW.trip_id AND resource_type_id=NEW.resource_type_id;
 IF t.kind<>'abattoir' OR t.status<>'returned' OR received IS NULL
  OR NOT (SELECT is_meat FROM pathologic_verify_resource_type WHERE resource_type_id=NEW.resource_type_id)
  OR EXISTS (SELECT 1 FROM pathologic_verify_stock_movement WHERE trip_id=NEW.trip_id AND resource_type_id=NEW.resource_type_id)
 THEN RAISE EXCEPTION 'Партии регистрируются до приемки возвращенного рейса'; END IF;
 IF NEW.quantity+(SELECT coalesce(sum(quantity),0) FROM pathologic_verify_meat_batch
  WHERE trip_id=NEW.trip_id AND resource_type_id=NEW.resource_type_id AND batch_id<>NEW.batch_id)>received
 THEN RAISE EXCEPTION 'Количество партий превышает полученный груз'; END IF;
 RETURN NEW;
END $$;
CREATE TRIGGER pathologic_verify_check_batch BEFORE INSERT OR UPDATE ON pathologic_verify_meat_batch FOR EACH ROW EXECUTE FUNCTION pathologic_verify_batch_guard();

CREATE FUNCTION pathologic_verify_stock_guard() RETURNS trigger LANGUAGE plpgsql AS $$
DECLARE t pathologic_verify_courier_trip; i pathologic_verify_trip_item; w pathologic_verify_warehouse; allowed numeric;
BEGIN
 SELECT * INTO STRICT t FROM pathologic_verify_courier_trip WHERE trip_id=NEW.trip_id FOR UPDATE;
 SELECT * INTO STRICT i FROM pathologic_verify_trip_item WHERE trip_id=NEW.trip_id AND resource_type_id=NEW.resource_type_id;
 SELECT * INTO STRICT w FROM pathologic_verify_warehouse WHERE warehouse_id=NEW.warehouse_id FOR UPDATE;
 IF NEW.operation='receipt' THEN
  IF t.kind='district' OR t.status<>'returned' OR NOT w.is_central
  THEN RAISE EXCEPTION 'Приемка возможна на центральный склад после возвращения'; END IF;
  allowed := i.actual_quantity;
  IF t.kind='abattoir' THEN
   SELECT sum(quantity) FILTER (WHERE inspection_status='approved') INTO allowed
   FROM pathologic_verify_meat_batch WHERE trip_id=NEW.trip_id AND resource_type_id=NEW.resource_type_id
   HAVING sum(quantity)=i.actual_quantity AND count(*)=count(inspection_status);
   IF NOT FOUND THEN RAISE EXCEPTION 'Все партии должны быть учтены и проверены'; END IF;
  END IF;
 ELSIF NEW.operation='dispatch' THEN
  IF t.kind<>'district' OR t.status NOT IN ('accepted','in_transit') OR NOT w.is_central
  THEN RAISE EXCEPTION 'Выдача возможна с центрального склада для доставки'; END IF;
  allowed := -i.planned_quantity;
 ELSIF NEW.operation='delivery' THEN
  IF t.kind<>'district' OR t.status<>'in_transit' OR w.warehouse_id IS DISTINCT FROM t.to_warehouse_id
  THEN RAISE EXCEPTION 'Неверный склад или состояние доставки'; END IF;
  SELECT -quantity INTO allowed FROM pathologic_verify_stock_movement
  WHERE trip_id=NEW.trip_id AND resource_type_id=NEW.resource_type_id AND operation='dispatch';
 END IF;
 IF allowed IS NULL OR NEW.quantity IS DISTINCT FROM allowed
 THEN RAISE EXCEPTION 'Движение не соответствует грузу'; END IF;
 IF NEW.quantity+coalesce((SELECT quantity FROM pathologic_verify_stock
  WHERE warehouse_id=NEW.warehouse_id AND resource_type_id=NEW.resource_type_id),0)<0
 THEN RAISE EXCEPTION 'Недостаточно ресурса'; END IF;
 RETURN NEW;
END $$;
CREATE TRIGGER pathologic_verify_check_stock BEFORE INSERT ON pathologic_verify_stock_movement FOR EACH ROW EXECUTE FUNCTION pathologic_verify_stock_guard();

CREATE FUNCTION pathologic_verify_notify_visit() RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN
 INSERT INTO pathologic_verify_notification(user_id,visit_id,message)
 VALUES (NEW.patient_id,NEW.visit_id,CASE
  WHEN NEW.status='completed' THEN 'Опубликован результат осмотра'
  WHEN NEW.status='cancelled' THEN 'Прием отменен'
  WHEN TG_OP='INSERT' THEN 'Назначен прием'
  ELSE 'Запись на прием изменена' END);
 INSERT INTO pathologic_verify_audit_log(user_id,table_name,operation,record_key)
 VALUES (NEW.doctor_id,'medical_visit',TG_OP,NEW.visit_id::text);
 RETURN NEW;
END $$;
CREATE TRIGGER pathologic_verify_visit_notification AFTER INSERT OR UPDATE OF patient_id,doctor_id,scheduled_at,status,symptoms,health_state,prescription,examined_at
 ON pathologic_verify_medical_visit FOR EACH ROW EXECUTE FUNCTION pathologic_verify_notify_visit();

CREATE FUNCTION pathologic_verify_change_quarantine(p_district int,p_assessment int,p_action text,
 p_text text,p_reason text,p_author int) RETURNS int LANGUAGE plpgsql AS $$
DECLARE a pathologic_verify_assessment; q int; v int;
BEGIN
 PERFORM 1 FROM pathologic_verify_district WHERE district_id=p_district FOR UPDATE;
 SELECT * INTO STRICT a FROM pathologic_verify_assessment WHERE district_id=p_district
 ORDER BY created_at DESC,assessment_id DESC LIMIT 1;
 IF a.assessment_id IS DISTINCT FROM p_assessment OR (a.recommendation='clear')<>(p_action='close')
 THEN RAISE EXCEPTION 'Нужна актуальная рекомендация врача'; END IF;
 IF p_action='create' THEN
  INSERT INTO pathologic_verify_quarantine_order(district_id) VALUES(p_district) RETURNING order_id INTO q;
 ELSE
  SELECT order_id INTO STRICT q FROM pathologic_verify_quarantine_order
  WHERE district_id=p_district AND status='active';
 END IF;
 INSERT INTO pathologic_verify_order_version(order_id,number,assessment_id,author_id,action,restrictions,reason)
 SELECT q,coalesce(max(number),0)+1,p_assessment,p_author,p_action,p_text,p_reason
 FROM pathologic_verify_order_version WHERE order_id=q RETURNING version_id INTO v;
 IF p_action='close' THEN
  UPDATE pathologic_verify_quarantine_order SET status='closed' WHERE order_id=q;
 ELSIF p_action='change' THEN
  UPDATE pathologic_verify_quarantine_order SET status=status WHERE order_id=q;
 END IF;
 INSERT INTO pathologic_verify_notification(user_id,version_id,message)
 SELECT user_id,v,CASE p_action WHEN 'create' THEN 'В районе введен карантин'
  WHEN 'change' THEN 'Ограничения карантина изменены' ELSE 'Карантин в районе снят' END
 FROM pathologic_verify_app_user WHERE district_id=p_district;
 INSERT INTO pathologic_verify_audit_log(user_id,table_name,operation,record_key)
 VALUES(p_author,'order_version','INSERT',v::text);
 RETURN v;
END $$;

CREATE PROCEDURE pathologic_verify_dispatch_delivery(p_trip int,p_author int) LANGUAGE plpgsql AS $$
DECLARE t pathologic_verify_courier_trip; req pathologic_verify_resource_request; target pathologic_verify_warehouse; central int;
BEGIN
 SELECT * INTO STRICT t FROM pathologic_verify_courier_trip
 WHERE trip_id=p_trip AND kind='district' AND status='accepted' FOR UPDATE;
 SELECT * INTO STRICT req FROM pathologic_verify_resource_request WHERE request_id=t.request_id FOR UPDATE;
 IF req.status<>'assigned' THEN RAISE EXCEPTION 'Заявка не готова к отправлению'; END IF;
 SELECT * INTO STRICT target FROM pathologic_verify_warehouse WHERE warehouse_id=t.to_warehouse_id FOR SHARE;
 IF target.is_central OR target.district_id<>req.district_id
 THEN RAISE EXCEPTION 'Нужен нецентральный склад района заявки'; END IF;
 IF NOT EXISTS (SELECT 1 FROM pathologic_verify_trip_item WHERE trip_id=p_trip)
 THEN RAISE EXCEPTION 'Груз не указан'; END IF;
 IF EXISTS (
  SELECT 1 FROM (SELECT * FROM pathologic_verify_request_item WHERE request_id=req.request_id) r
  FULL JOIN (SELECT * FROM pathologic_verify_trip_item WHERE trip_id=p_trip) i USING(resource_type_id)
  WHERE r.quantity IS DISTINCT FROM i.planned_quantity
 ) THEN RAISE EXCEPTION 'Груз не соответствует заявке'; END IF;
 SELECT warehouse_id INTO STRICT central FROM pathologic_verify_warehouse WHERE is_central FOR UPDATE;
 INSERT INTO pathologic_verify_stock_movement(warehouse_id,trip_id,resource_type_id,operation,quantity,author_id)
 SELECT central,p_trip,resource_type_id,'dispatch',-planned_quantity,p_author
 FROM pathologic_verify_trip_item WHERE trip_id=p_trip ORDER BY resource_type_id;
 UPDATE pathologic_verify_courier_trip SET status='in_transit' WHERE trip_id=p_trip;
 UPDATE pathologic_verify_resource_request SET status='in_transit' WHERE request_id=req.request_id;
 INSERT INTO pathologic_verify_audit_log(user_id,table_name,operation,record_key)
 VALUES(p_author,'courier_trip','DISPATCH',p_trip::text);
END $$;

CREATE PROCEDURE pathologic_verify_finish_trip(p_trip int,p_confirmation text,p_author int) LANGUAGE plpgsql AS $$
DECLARE t pathologic_verify_courier_trip;
BEGIN
 SELECT * INTO STRICT t FROM pathologic_verify_courier_trip WHERE trip_id=p_trip AND status='in_transit' FOR UPDATE;
 IF t.kind='district' THEN
  INSERT INTO pathologic_verify_stock_movement(warehouse_id,trip_id,resource_type_id,operation,quantity,author_id)
  SELECT t.to_warehouse_id,p_trip,resource_type_id,'delivery',-quantity,p_author
  FROM pathologic_verify_stock_movement WHERE trip_id=p_trip AND operation='dispatch' ORDER BY resource_type_id;
  IF NOT FOUND THEN RAISE EXCEPTION 'Нет переданного груза'; END IF;
  UPDATE pathologic_verify_resource_request SET status='delivered' WHERE request_id=t.request_id;
  UPDATE pathologic_verify_courier_trip SET status='delivered',result=p_confirmation WHERE trip_id=p_trip;
 ELSE
  IF NOT EXISTS (SELECT 1 FROM pathologic_verify_trip_item WHERE trip_id=p_trip)
   OR EXISTS (SELECT 1 FROM pathologic_verify_trip_item WHERE trip_id=p_trip AND actual_quantity IS NULL)
  THEN RAISE EXCEPTION 'Полученный груз не указан'; END IF;
  UPDATE pathologic_verify_courier_trip SET status='returned',result=p_confirmation WHERE trip_id=p_trip;
 END IF;
 INSERT INTO pathologic_verify_audit_log(user_id,table_name,operation,record_key)
 VALUES(p_author,'courier_trip','FINISH',p_trip::text);
END $$;

CREATE FUNCTION pathologic_verify_receive_resource(p_trip int,p_resource int,p_author int) RETURNS int LANGUAGE plpgsql AS $$
DECLARE source text; received numeric; accepted numeric; central int; movement int;
BEGIN
 SELECT kind INTO STRICT source FROM pathologic_verify_courier_trip
 WHERE trip_id=p_trip AND kind<>'district' AND status='returned' FOR UPDATE;
 SELECT i.actual_quantity INTO STRICT received
 FROM pathologic_verify_trip_item i JOIN pathologic_verify_resource_type r USING(resource_type_id)
 WHERE i.trip_id=p_trip AND r.resource_type_id=p_resource AND (source='abattoir')=r.is_meat;
 accepted := received;
 IF source='abattoir' THEN
  SELECT sum(quantity) FILTER (WHERE inspection_status='approved') INTO accepted FROM pathologic_verify_meat_batch
  WHERE trip_id=p_trip AND resource_type_id=p_resource
  HAVING sum(quantity)=received AND count(*)=count(inspection_status);
  IF NOT FOUND THEN RAISE EXCEPTION 'Все партии должны быть учтены и проверены'; END IF;
 END IF;
 IF coalesce(accepted,0)<=0 THEN RAISE EXCEPTION 'Нет ресурсов для приемки'; END IF;
 SELECT warehouse_id INTO STRICT central FROM pathologic_verify_warehouse WHERE is_central FOR UPDATE;
 INSERT INTO pathologic_verify_stock_movement(warehouse_id,trip_id,resource_type_id,operation,quantity,author_id)
 VALUES(central,p_trip,p_resource,'receipt',accepted,p_author) RETURNING movement_id INTO movement;
 INSERT INTO pathologic_verify_audit_log(user_id,table_name,operation,record_key)
 VALUES(p_author,'stock_movement','INSERT',movement::text);
 RETURN movement;
END $$;

CREATE PROCEDURE pathologic_verify_finish_expedition(p_expedition int,p_report text,p_labels text[]) LANGUAGE plpgsql AS $$
DECLARE author int;
BEGIN
 UPDATE pathologic_verify_expedition SET status='completed',report=p_report
 WHERE expedition_id=p_expedition AND status='in_progress' RETURNING coordinator_id INTO author;
 IF NOT FOUND THEN RAISE EXCEPTION 'Экспедиция еще не отправлена или уже завершена'; END IF;
 INSERT INTO pathologic_verify_sample(expedition_id,label) SELECT p_expedition,unnest(coalesce(p_labels,ARRAY[]::text[]));
 INSERT INTO pathologic_verify_audit_log(user_id,table_name,operation,record_key)
 VALUES(author,'expedition','FINISH',p_expedition::text);
END $$;

CREATE PROCEDURE pathologic_verify_complete_relocation(p_relocation int) LANGUAGE plpgsql AS $$
DECLARE r pathologic_verify_relocation; resident pathologic_verify_app_user; health text;
BEGIN
 SELECT * INTO STRICT r FROM pathologic_verify_relocation WHERE relocation_id=p_relocation AND status='planned' FOR UPDATE;
 SELECT * INTO STRICT resident FROM pathologic_verify_app_user WHERE user_id=r.resident_id FOR UPDATE;
 IF resident.district_id<>r.from_district_id THEN RAISE EXCEPTION 'Исходный район уже изменился'; END IF;
 PERFORM 1 FROM pathologic_verify_district WHERE district_id IN (r.from_district_id,r.to_district_id) ORDER BY district_id FOR UPDATE;
 SELECT health_state INTO health FROM pathologic_verify_medical_visit WHERE patient_id=r.resident_id AND status='completed'
 ORDER BY examined_at DESC,visit_id DESC LIMIT 1;
 IF health IS DISTINCT FROM 'healthy'
  OR (SELECT state FROM pathologic_verify_assessment WHERE district_id=r.to_district_id
      ORDER BY created_at DESC,assessment_id DESC LIMIT 1) IS DISTINCT FROM 'safe'
  OR EXISTS (SELECT 1 FROM pathologic_verify_quarantine_order WHERE district_id=r.to_district_id AND status='active')
 THEN RAISE EXCEPTION 'Последний осмотр не подтверждает здоровье или район назначения небезопасен'; END IF;
 IF EXISTS (SELECT 1 FROM pathologic_verify_quarantine_order WHERE district_id=r.from_district_id AND status='active')
  AND NOT resident.exit_allowed THEN RAISE EXCEPTION 'Нужно разрешение на выход из карантина'; END IF;
 UPDATE pathologic_verify_app_user SET district_id=r.to_district_id WHERE user_id=r.resident_id;
 UPDATE pathologic_verify_relocation SET status='completed' WHERE relocation_id=p_relocation;
 INSERT INTO pathologic_verify_audit_log(user_id,table_name,operation,record_key)
 VALUES(r.coordinator_id,'relocation','FINISH',p_relocation::text);
END $$;

CREATE VIEW pathologic_verify_public_map AS
 SELECT d.district_id,d.name,o.order_id IS NOT NULL AS quarantine,
  (SELECT restrictions FROM pathologic_verify_order_version WHERE order_id=o.order_id ORDER BY number DESC LIMIT 1) AS restrictions
 FROM pathologic_verify_district d LEFT JOIN pathologic_verify_quarantine_order o ON o.district_id=d.district_id AND o.status='active';

CREATE INDEX pathologic_verify_users_by_district ON pathologic_verify_app_user(district_id);
CREATE INDEX pathologic_verify_latest_assessment ON pathologic_verify_assessment(district_id,created_at DESC,assessment_id DESC);
CREATE INDEX pathologic_verify_warehouse_resources ON pathologic_verify_stock_movement(warehouse_id,resource_type_id);
CREATE INDEX pathologic_verify_patient_history ON pathologic_verify_medical_visit(patient_id,examined_at DESC,visit_id DESC) WHERE status='completed';
CREATE INDEX pathologic_verify_unread_notifications ON pathologic_verify_notification(user_id,created_at DESC,notification_id DESC) WHERE read_at IS NULL;
CREATE INDEX pathologic_verify_courier_queue ON pathologic_verify_courier_trip(courier_id,created_at,trip_id) WHERE status IN ('planned','accepted','in_transit');
CREATE INDEX pathologic_verify_district_requests ON pathologic_verify_resource_request(district_id,status,created_at);

-- Идентификаторы получаем из последовательностей через RETURNING.
DO $$
DECLARE d1 int; d2 int; d3 int; coordinator int; doctor int; keeper int; courier int; resident int;
 meat int; medicine int; protection int; central int; target int; a int; trip int; req int; expedition_key int;
BEGIN
 INSERT INTO pathologic_verify_district(name) VALUES('Кожевенный') RETURNING district_id INTO d1;
 INSERT INTO pathologic_verify_district(name) VALUES('Заводской') RETURNING district_id INTO d2;
 INSERT INTO pathologic_verify_district(name) VALUES('Каменный') RETURNING district_id INTO d3;
 INSERT INTO pathologic_verify_app_user(login,password_hash,name,role,district_id)
 VALUES('coordinator','$2a$12$R9h/cIPz0gi.URNNX3kh2OPST9/PgBkqquzi.Ss7KIUgO2t0jWMUW','Координатор','coordinator',d1) RETURNING user_id INTO coordinator;
 INSERT INTO pathologic_verify_app_user(login,password_hash,name,role,district_id)
 VALUES('doctor','$2a$12$R9h/cIPz0gi.URNNX3kh2OPST9/PgBkqquzi.Ss7KIUgO2t0jWMUW','Врач','doctor',d1) RETURNING user_id INTO doctor;
 INSERT INTO pathologic_verify_app_user(login,password_hash,name,role,district_id)
 VALUES('keeper','$2a$12$R9h/cIPz0gi.URNNX3kh2OPST9/PgBkqquzi.Ss7KIUgO2t0jWMUW','Кладовщик','storekeeper',d2) RETURNING user_id INTO keeper;
 INSERT INTO pathologic_verify_app_user(login,password_hash,name,role,district_id)
 VALUES('courier','$2a$12$R9h/cIPz0gi.URNNX3kh2OPST9/PgBkqquzi.Ss7KIUgO2t0jWMUW','Курьер','courier',d2) RETURNING user_id INTO courier;
 INSERT INTO pathologic_verify_app_user(login,password_hash,name,role,district_id)
 VALUES('resident','$2a$12$R9h/cIPz0gi.URNNX3kh2OPST9/PgBkqquzi.Ss7KIUgO2t0jWMUW','Житель','resident',d1) RETURNING user_id INTO resident;

 INSERT INTO pathologic_verify_resource_type(name,unit,is_meat) VALUES('Мясо','кг',true) RETURNING resource_type_id INTO meat;
 INSERT INTO pathologic_verify_resource_type(name,unit,is_meat) VALUES('Лекарства','упаковка',false) RETURNING resource_type_id INTO medicine;
 INSERT INTO pathologic_verify_resource_type(name,unit) VALUES('Средства защиты','шт') RETURNING resource_type_id INTO protection;
 INSERT INTO pathologic_verify_resource_type(name,unit) VALUES('Дезинфекция','л');
 INSERT INTO pathologic_verify_warehouse(name,district_id,is_central) VALUES('Центральный склад',d2,true) RETURNING warehouse_id INTO central;
 INSERT INTO pathologic_verify_warehouse(name,district_id) VALUES('Склад Кожевенного',d1),('Склад Заводского',d2),('Склад Каменного',d3);
 INSERT INTO pathologic_verify_warehouse(name,district_id) VALUES('Резервный склад Кожевенного',d1) RETURNING warehouse_id INTO target;

 INSERT INTO pathologic_verify_assessment(district_id,doctor_id,state,recommendation,reason)
 VALUES(d1,doctor,'infected','quarantine','Обнаружены заболевшие') RETURNING assessment_id INTO a;
 INSERT INTO pathologic_verify_assessment(district_id,doctor_id,state,recommendation,reason)
 VALUES(d2,doctor,'safe','clear','Заболевших нет'),(d3,doctor,'safe','clear','Район обследован');
 PERFORM pathologic_verify_change_quarantine(d1,a,'create','Ограничить выход из района','Рекомендация врача',coordinator);
 INSERT INTO pathologic_verify_medical_visit(patient_id,doctor_id,scheduled_at,status,symptoms,health_state,prescription,examined_at)
 VALUES(resident,doctor,clock_timestamp()-interval '2 days','completed','Симптомов нет','healthy','Наблюдение',clock_timestamp()-interval '2 days');

 INSERT INTO pathologic_verify_courier_trip(kind,pickup_point,courier_id,coordinator_id,status)
 VALUES('station','Железнодорожная станция',courier,coordinator,'in_transit') RETURNING trip_id INTO trip;
 INSERT INTO pathologic_verify_trip_item(trip_id,resource_type_id,planned_quantity,actual_quantity)
 VALUES(trip,medicine,100,100),(trip,protection,50,50);
 CALL pathologic_verify_finish_trip(trip,'Припасы доставлены',courier);
 PERFORM pathologic_verify_receive_resource(trip,medicine,keeper),pathologic_verify_receive_resource(trip,protection,keeper);
 INSERT INTO pathologic_verify_courier_trip(kind,pickup_point,courier_id,coordinator_id,status)
 VALUES('abattoir','Бойня',courier,coordinator,'in_transit') RETURNING trip_id INTO trip;
 INSERT INTO pathologic_verify_trip_item(trip_id,resource_type_id,planned_quantity,actual_quantity) VALUES(trip,meat,40,40);
 CALL pathologic_verify_finish_trip(trip,'Мясо доставлено',courier);
 INSERT INTO pathologic_verify_meat_batch(trip_id,resource_type_id,batch_number,quantity,inspected_by,inspection_status,conclusion)
 VALUES(trip,meat,'MEAT-001',25,doctor,'approved','Допущена'),(trip,meat,'MEAT-002',15,doctor,'approved','Допущена');
 PERFORM pathologic_verify_receive_resource(trip,meat,keeper);

 INSERT INTO pathologic_verify_resource_request(district_id,requester_id,reason,status)
 VALUES(d1,coordinator,'Обеспечить район','assigned') RETURNING request_id INTO req;
 INSERT INTO pathologic_verify_request_item(request_id,resource_type_id,quantity) VALUES(req,medicine,10),(req,protection,5);
 INSERT INTO pathologic_verify_courier_trip(kind,pickup_point,courier_id,coordinator_id,request_id,to_warehouse_id,status)
 VALUES('district','Центральный склад',courier,coordinator,req,target,'accepted') RETURNING trip_id INTO trip;
 INSERT INTO pathologic_verify_trip_item(trip_id,resource_type_id,planned_quantity) VALUES(trip,medicine,10),(trip,protection,5);
 CALL pathologic_verify_dispatch_delivery(trip,keeper);
 CALL pathologic_verify_finish_trip(trip,'Груз передан району',courier);

 INSERT INTO pathologic_verify_expedition(district_id,coordinator_id,responsible_id,goal,status)
 VALUES(d1,coordinator,doctor,'Собрать образцы','in_progress') RETURNING expedition_id INTO expedition_key;
 CALL pathologic_verify_finish_expedition(expedition_key,'Получены образцы',ARRAY['Образец A','Образец B']);
 INSERT INTO pathologic_verify_experiment(sample_id,doctor_id,goal,result,conclusion)
 SELECT sample_id,doctor,'Проверить образец','uncertain','Результат неопределенный'
 FROM pathologic_verify_sample WHERE expedition_id=expedition_key AND label='Образец A';
 UPDATE pathologic_verify_app_user SET exit_allowed=true,permission_reason='Выход разрешен после осмотра' WHERE user_id=resident;
 INSERT INTO pathologic_verify_relocation(resident_id,from_district_id,to_district_id,coordinator_id,reason)
 VALUES(resident,d1,d2,coordinator,'Переселить в безопасный район');
END $$;

\set ON_ERROR_STOP on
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
 SELECT district_id INTO d1 FROM pathologic_verify_district WHERE name='Кожевенный';
 SELECT district_id INTO d2 FROM pathologic_verify_district WHERE name='Заводской';
 SELECT district_id INTO d3 FROM pathologic_verify_district WHERE name='Каменный';
 SELECT user_id INTO doctor FROM pathologic_verify_app_user WHERE login='doctor';
 SELECT user_id INTO coordinator FROM pathologic_verify_app_user WHERE login='coordinator';
 SELECT user_id INTO courier FROM pathologic_verify_app_user WHERE login='courier';
 SELECT user_id INTO keeper FROM pathologic_verify_app_user WHERE login='keeper';
 SELECT user_id INTO resident FROM pathologic_verify_app_user WHERE login='resident';
 SELECT resource_type_id INTO meat FROM pathologic_verify_resource_type WHERE name='Мясо';
 SELECT resource_type_id INTO medicine FROM pathologic_verify_resource_type WHERE name='Лекарства';
 SELECT resource_type_id INTO protection FROM pathologic_verify_resource_type WHERE name='Средства защиты';
 SELECT warehouse_id INTO central FROM pathologic_verify_warehouse WHERE is_central;
 SELECT warehouse_id INTO target FROM pathologic_verify_warehouse WHERE name='Резервный склад Кожевенного';
 SELECT warehouse_id INTO other_warehouse FROM pathologic_verify_warehouse WHERE name='Склад Кожевенного';

 PERFORM pg_temp.check_true((SELECT count(*)=20 FROM information_schema.tables WHERE table_schema=current_schema() AND table_type='BASE TABLE' AND table_name LIKE 'pathologic\_verify\_%' ESCAPE '\'),'20 таблиц');
 PERFORM pg_temp.check_true((SELECT count(*)=133 FROM information_schema.columns WHERE table_schema=current_schema() AND table_name IN (SELECT table_name FROM information_schema.tables WHERE table_schema=current_schema() AND table_type='BASE TABLE' AND table_name LIKE 'pathologic\_verify\_%' ESCAPE '\')),'133 поля');
 PERFORM pg_temp.check_true((SELECT count(*)=39 FROM pg_constraint WHERE contype='f' AND connamespace=current_schema()::regnamespace AND conrelid IN (SELECT oid FROM pg_class WHERE relnamespace=current_schema()::regnamespace AND relname LIKE 'pathologic\_verify\_%' ESCAPE '\')),'39 внешних ключей');
 PERFORM pg_temp.check_true((SELECT count(*)=10 FROM information_schema.columns WHERE table_schema=current_schema() AND column_name='updated_at' AND table_name LIKE 'pathologic\_verify\_%' ESCAPE '\'),'10 полей updated_at');
 PERFORM pg_temp.check_true((SELECT count(*)=18 FROM information_schema.columns WHERE table_schema=current_schema() AND column_default LIKE 'nextval(%' AND table_name LIKE 'pathologic\_verify\_%' ESCAPE '\'),'18 последовательностей serial');
 PERFORM pg_temp.check_true((SELECT count(*)=2 FROM pathologic_verify_warehouse WHERE district_id=d1),'Несколько складов в районе');
 INSERT INTO pathologic_verify_warehouse(name,district_id) VALUES('Дополнительный тестовый склад',d1);
 PERFORM pg_temp.check_true((SELECT count(*)=3 FROM pathologic_verify_warehouse WHERE district_id=d1),'Третий склад в районе');
 PERFORM pg_temp.expect_failure(format('INSERT INTO pathologic_verify_warehouse(name,district_id,is_central) VALUES(%L,%s,true)','Второй центральный',d3),'23505','Единственный центральный склад');
 PERFORM pg_temp.expect_failure('INSERT INTO pathologic_verify_warehouse(name,district_id) VALUES(''Без района'',NULL)','23502','Район склада обязателен');
 PERFORM pg_temp.check_true((SELECT quantity=10 FROM pathologic_verify_stock WHERE warehouse_id=target AND resource_type_id=medicine),'Доставка на выбранный склад');
 PERFORM pg_temp.check_true(NOT EXISTS(SELECT 1 FROM pathologic_verify_stock WHERE warehouse_id=other_warehouse),'Другой склад района не получил груз');
 PERFORM pg_temp.check_true((SELECT quantity=90 FROM pathologic_verify_stock WHERE warehouse_id=central AND resource_type_id=medicine),'Остаток лекарств 90');
 PERFORM pg_temp.expect_failure(format('UPDATE pathologic_verify_warehouse SET district_id=%s WHERE warehouse_id=%s',d2,target),'P0001','Нельзя нарушить сохраненный маршрут');

 INSERT INTO pathologic_verify_resource_request(district_id,requester_id,reason,status)
 VALUES(d1,coordinator,'Проверка доставки','assigned') RETURNING request_id INTO req;
 PERFORM pg_temp.expect_failure(format('INSERT INTO pathologic_verify_courier_trip(kind,pickup_point,courier_id,coordinator_id,request_id,to_warehouse_id) VALUES(''district'',''Центральный склад'',%s,%s,%s,%s)',courier,coordinator,req,central),'P0001','Центральный склад не назначение района');
 PERFORM pg_temp.expect_failure(format('INSERT INTO pathologic_verify_courier_trip(kind,pickup_point,courier_id,coordinator_id,request_id,to_warehouse_id) VALUES(''district'',''Центральный склад'',%s,%s,%s,(SELECT warehouse_id FROM pathologic_verify_warehouse WHERE name=''Склад Каменного''))',courier,coordinator,req),'P0001','Склад чужого района');
 PERFORM pg_temp.expect_failure(format('INSERT INTO pathologic_verify_courier_trip(kind,pickup_point,courier_id,coordinator_id,request_id) VALUES(''district'',''Центральный склад'',%s,%s,%s)',courier,coordinator,req),'23514','Склад назначения обязателен');
 PERFORM pg_temp.expect_failure(format('INSERT INTO pathologic_verify_courier_trip(kind,courier_id,coordinator_id) VALUES(''station'',%s,%s)',courier,coordinator),'23502','pickup_point не NULL');
 PERFORM pg_temp.expect_failure(format('INSERT INTO pathologic_verify_courier_trip(kind,pickup_point,courier_id,coordinator_id) VALUES(''station'',''  '',%s,%s)',courier,coordinator),'23514','pickup_point не пуст');
 INSERT INTO pathologic_verify_courier_trip(kind,pickup_point,courier_id,coordinator_id,request_id,to_warehouse_id,status)
 VALUES('district','Центральный склад',courier,coordinator,req,target,'accepted') RETURNING trip_id INTO trip;
 PERFORM pg_temp.expect_failure(format('CALL pathologic_verify_dispatch_delivery(%s,%s)',trip,keeper),'P0001','Пустой груз');
 INSERT INTO pathologic_verify_request_item(request_id,resource_type_id,quantity) VALUES(req,medicine,1),(req,protection,999);
 INSERT INTO pathologic_verify_trip_item(trip_id,resource_type_id,planned_quantity) VALUES(trip,medicine,1),(trip,protection,999);
 SELECT quantity INTO before_balance FROM pathologic_verify_stock WHERE warehouse_id=central AND resource_type_id=medicine;
 PERFORM pg_temp.expect_failure(format('CALL pathologic_verify_dispatch_delivery(%s,%s)',trip,keeper),'P0001','Выдача сверх остатка');
 PERFORM pg_temp.check_true(NOT EXISTS(SELECT 1 FROM pathologic_verify_stock_movement WHERE trip_id=trip),'Выдача откатилась целиком');
 PERFORM pg_temp.check_true((SELECT quantity=before_balance FROM pathologic_verify_stock WHERE warehouse_id=central AND resource_type_id=medicine),'Первая позиция также откатилась');
 PERFORM pg_temp.check_true((SELECT status='accepted' FROM pathologic_verify_courier_trip WHERE trip_id=trip) AND (SELECT status='assigned' FROM pathologic_verify_resource_request WHERE request_id=req),'Статусы сохранились после отказа');
 UPDATE pathologic_verify_trip_item SET planned_quantity=998 WHERE trip_id=trip AND resource_type_id=protection;
 PERFORM pg_temp.expect_failure(format('CALL pathologic_verify_dispatch_delivery(%s,%s)',trip,keeper),'P0001','Груз не равен заявке');
 SELECT trip_id INTO trip FROM pathologic_verify_courier_trip WHERE kind='station' AND status='returned' ORDER BY trip_id LIMIT 1;
 PERFORM pg_temp.expect_failure(format('SELECT pathologic_verify_receive_resource(%s,%s,%s)',trip,medicine,keeper),'23505','Повторная приемка');
 PERFORM pg_temp.expect_failure(format('UPDATE pathologic_verify_trip_item SET planned_quantity=101 WHERE trip_id=%s AND resource_type_id=%s',trip,medicine),'P0001','Груз после проведения защищен');

 INSERT INTO pathologic_verify_courier_trip(kind,pickup_point,courier_id,coordinator_id,status,result)
 VALUES('abattoir','Тестовая бойня',courier,coordinator,'returned','Вернулся') RETURNING trip_id INTO trip;
 INSERT INTO pathologic_verify_trip_item(trip_id,resource_type_id,planned_quantity,actual_quantity) VALUES(trip,meat,30,30);
 INSERT INTO pathologic_verify_meat_batch(trip_id,resource_type_id,batch_number,quantity)
 VALUES(trip,meat,'TEST-PENDING',10) RETURNING batch_id INTO batch;
 PERFORM pg_temp.expect_failure(format('SELECT pathologic_verify_receive_resource(%s,%s,%s)',trip,meat,keeper),'P0001','Неполный набор партий');
 INSERT INTO pathologic_verify_meat_batch(trip_id,resource_type_id,batch_number,quantity,inspected_by,inspection_status,conclusion)
 VALUES(trip,meat,'TEST-REJECTED',20,doctor,'rejected','Не допущена');
 PERFORM pg_temp.expect_failure(format('SELECT pathologic_verify_receive_resource(%s,%s,%s)',trip,meat,keeper),'P0001','Непроверенная партия блокирует приемку');
 PERFORM pg_temp.expect_failure(format('UPDATE pathologic_verify_meat_batch SET inspection_status=''unknown'',inspected_by=%s,conclusion=''Тест'' WHERE batch_id=%s',doctor,batch),'23514','Только два значения inspection_status');
 PERFORM pg_temp.expect_failure(format('UPDATE pathologic_verify_meat_batch SET inspection_status=''approved'' WHERE batch_id=%s',batch),'23514','Решение, врач и заключение вместе');
 UPDATE pathologic_verify_meat_batch SET inspection_status='approved',inspected_by=doctor,conclusion='Допущена' WHERE batch_id=batch;
 PERFORM pg_temp.check_true((SELECT updated_at IS NOT NULL FROM pathologic_verify_meat_batch WHERE batch_id=batch),'Время проверки партии');
 PERFORM pathologic_verify_receive_resource(trip,meat,keeper);
 PERFORM pg_temp.check_true((SELECT quantity=10 FROM pathologic_verify_stock_movement WHERE trip_id=trip AND operation='receipt'),'Зачислено только допущенное мясо');
 PERFORM pg_temp.expect_failure(format('UPDATE pathologic_verify_meat_batch SET conclusion=''Исправлено'' WHERE batch_id=%s',batch),'P0001','Заключение партии защищено');

 SELECT updated_at INTO before_time FROM pathologic_verify_app_user WHERE user_id=resident;
 UPDATE pathologic_verify_app_user SET name=name||' тест' WHERE user_id=resident;
 PERFORM pg_temp.check_true((SELECT updated_at>before_time FROM pathologic_verify_app_user WHERE user_id=resident),'updated_at обновляется автоматически');
 PERFORM pg_temp.expect_failure(format('UPDATE pathologic_verify_app_user SET exit_allowed=true,permission_reason=NULL WHERE user_id=%s',resident),'23514','Для разрешения нужна причина');
 PERFORM pg_temp.check_true((SELECT exit_allowed FROM pathologic_verify_app_user WHERE user_id=resident),'Разрешение принадлежит жителю');
 SELECT relocation_id INTO move FROM pathologic_verify_relocation WHERE resident_id=resident AND status='planned';
 UPDATE pathologic_verify_app_user SET exit_allowed=false,permission_reason=NULL WHERE user_id=resident;
 PERFORM pg_temp.expect_failure(format('CALL pathologic_verify_complete_relocation(%s)',move),'P0001','Из карантина нельзя без разрешения');
 UPDATE pathologic_verify_app_user SET exit_allowed=true,permission_reason='Тестовый допуск' WHERE user_id=resident;
 PERFORM pg_temp.check_true((SELECT examined_at<clock_timestamp()-interval '24 hours' FROM pathologic_verify_medical_visit WHERE patient_id=resident AND status='completed' ORDER BY examined_at DESC LIMIT 1),'Осмотр старше суток для проверки');
 CALL pathologic_verify_complete_relocation(move);
 PERFORM pg_temp.check_true((SELECT district_id=d2 AND NOT exit_allowed AND permission_reason IS NULL FROM pathologic_verify_app_user WHERE user_id=resident),'Переезд и сброс разрешения');
 PERFORM pg_temp.check_true((SELECT status='completed' FROM pathologic_verify_relocation WHERE relocation_id=move),'Переселение завершено');
 PERFORM pg_temp.expect_failure(format('CALL pathologic_verify_complete_relocation(%s)',move),'P0002','Переселение нельзя завершить дважды');
 INSERT INTO pathologic_verify_relocation(resident_id,from_district_id,to_district_id,coordinator_id,reason)
 VALUES(resident,d2,d1,coordinator,'Небезопасное направление') RETURNING relocation_id INTO move;
 PERFORM pg_temp.expect_failure(format('CALL pathologic_verify_complete_relocation(%s)',move),'P0001','Небезопасный район назначения');
 PERFORM pg_temp.check_true((SELECT district_id=d2 FROM pathologic_verify_app_user WHERE user_id=resident),'Отказ не изменил район');
 INSERT INTO pathologic_verify_app_user(login,password_hash,name,role,district_id) VALUES('permit-test','test','Тест','resident',d1) RETURNING user_id INTO a;
 UPDATE pathologic_verify_app_user SET exit_allowed=true,permission_reason='Разрешение без переселения' WHERE user_id=a;
 PERFORM pg_temp.check_true((SELECT exit_allowed FROM pathologic_verify_app_user WHERE user_id=a) AND NOT EXISTS(SELECT 1 FROM pathologic_verify_relocation WHERE resident_id=a),'Разрешение без заявки');

 INSERT INTO pathologic_verify_resource_type(name,unit) VALUES('Новый препарат','упаковка') RETURNING resource_type_id INTO new_resource;
 PERFORM pg_temp.check_true(NOT EXISTS(SELECT 1 FROM pathologic_verify_stock WHERE resource_type_id=new_resource),'Новый ресурс без изменения DDL и без начального остатка');
 SELECT visit_id INTO visit FROM pathologic_verify_medical_visit WHERE patient_id=resident AND status='completed' LIMIT 1;
 PERFORM pg_temp.expect_failure(format('UPDATE pathologic_verify_medical_visit SET prescription=''Новое назначение'' WHERE visit_id=%s',visit),'P0001','Завершенный осмотр защищен');
 PERFORM pg_temp.check_true(EXISTS(SELECT 1 FROM pathologic_verify_notification WHERE visit_id=visit AND user_id=resident),'Уведомление об осмотре');
 PERFORM pg_temp.expect_failure(format('INSERT INTO pathologic_verify_notification(user_id,message) VALUES(%s,''Тест'')',resident),'23514','У уведомления ровно один источник');
 INSERT INTO pathologic_verify_expedition(district_id,coordinator_id,responsible_id,goal,status)
 VALUES(d1,coordinator,doctor,'Без находок','in_progress') RETURNING expedition_id INTO expedition_key;
 PERFORM pg_temp.expect_failure(format('CALL pathologic_verify_finish_expedition(%s,'' '',ARRAY[]::text[])',expedition_key),'23514','Отчет экспедиции обязателен');
 PERFORM pg_temp.check_true((SELECT status='in_progress' FROM pathologic_verify_expedition WHERE expedition_id=expedition_key),'Ошибка завершения экспедиции откатилась');
 CALL pathologic_verify_finish_expedition(expedition_key,'Образцы не найдены',ARRAY[]::text[]);
 PERFORM pg_temp.check_true((SELECT status='completed' FROM pathologic_verify_expedition WHERE expedition_id=expedition_key) AND NOT EXISTS(SELECT 1 FROM pathologic_verify_sample WHERE expedition_id=expedition_key),'Экспедиция без образцов допустима');
 SELECT sample_id INTO sample_key FROM pathologic_verify_experiment LIMIT 1;
 PERFORM pg_temp.expect_failure(format('INSERT INTO pathologic_verify_experiment(sample_id,doctor_id,goal) VALUES(%s,%s,''Повтор'')',sample_key,doctor),'23505','Один эксперимент на образец');
 PERFORM pg_temp.expect_failure('UPDATE pathologic_verify_experiment SET conclusion=''Исправлено''','P0001','Результат эксперимента защищен');
 PERFORM pg_temp.expect_failure('UPDATE pathologic_verify_assessment SET reason=''Исправлено''','P0001','Оценки неизменяемы');
 PERFORM pg_temp.check_true(EXISTS(SELECT 1 FROM pathologic_verify_audit_log WHERE table_name='relocation' AND operation='FINISH'),'Аудит критической операции');
 PERFORM pg_temp.check_true((SELECT quarantine FROM pathologic_verify_public_map WHERE district_id=d1),'Публичная карта карантина');
END $$;

SELECT current_setting('pathologic.check_count')::int AS passed_checks;
SELECT 'Проверки пройдены, тестовые изменения отменены' AS result;

ROLLBACK;