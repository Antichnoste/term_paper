CREATE FUNCTION immutable() RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN RAISE EXCEPTION 'Запись истории не изменяется и не удаляется'; END $$;
CREATE TRIGGER keep_history BEFORE UPDATE OR DELETE ON assessment FOR EACH ROW EXECUTE FUNCTION immutable();
CREATE TRIGGER keep_history BEFORE UPDATE OR DELETE ON order_version FOR EACH ROW EXECUTE FUNCTION immutable();
CREATE TRIGGER keep_history BEFORE UPDATE OR DELETE ON stock_movement FOR EACH ROW EXECUTE FUNCTION immutable();
CREATE TRIGGER keep_history BEFORE UPDATE OR DELETE ON sample FOR EACH ROW EXECUTE FUNCTION immutable();
CREATE TRIGGER keep_history BEFORE UPDATE OR DELETE ON audit_log FOR EACH ROW EXECUTE FUNCTION immutable();
CREATE TRIGGER keep_result BEFORE UPDATE OR DELETE ON medical_visit FOR EACH ROW WHEN (OLD.status='completed') EXECUTE FUNCTION immutable();
CREATE TRIGGER keep_result BEFORE UPDATE OR DELETE ON experiment FOR EACH ROW WHEN (OLD.result IS NOT NULL) EXECUTE FUNCTION immutable();
CREATE TRIGGER keep_result BEFORE UPDATE OR DELETE ON meat_batch FOR EACH ROW WHEN (OLD.inspected_by IS NOT NULL) EXECUTE FUNCTION immutable();

CREATE FUNCTION stock_guard() RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN
 PERFORM 1 FROM warehouse WHERE warehouse_id = NEW.warehouse_id FOR UPDATE;
 IF NEW.quantity + coalesce((SELECT quantity FROM stock
  WHERE warehouse_id = NEW.warehouse_id AND resource_id = NEW.resource_id), 0) < 0
 THEN RAISE EXCEPTION 'Недостаточно ресурса'; END IF;
 RETURN NEW;
END $$;
CREATE TRIGGER check_stock BEFORE INSERT ON stock_movement FOR EACH ROW EXECUTE FUNCTION stock_guard();

CREATE FUNCTION batch_guard() RETURNS trigger LANGUAGE plpgsql AS $$
DECLARE t courier_trip;
BEGIN
 SELECT * INTO STRICT t FROM courier_trip WHERE trip_id = NEW.trip_id FOR UPDATE;
 IF t.kind<>'abattoir' OR t.status<>'returned'
  OR EXISTS (SELECT 1 FROM stock_movement WHERE trip_id=NEW.trip_id AND resource_id=NEW.resource_id)
 THEN RAISE EXCEPTION 'Партии регистрируются до приемки возвращенного рейса'; END IF;
 IF NEW.quantity+(SELECT coalesce(sum(quantity),0) FROM meat_batch
  WHERE trip_id=NEW.trip_id AND resource_id=NEW.resource_id AND batch_id <> NEW.batch_id)
  >(SELECT actual_quantity FROM trip_item WHERE trip_id=NEW.trip_id AND resource_id=NEW.resource_id)
 THEN RAISE EXCEPTION 'Количество партий превышает полученный груз'; END IF;
 RETURN NEW;
END $$;
CREATE TRIGGER check_batch BEFORE INSERT OR UPDATE ON meat_batch FOR EACH ROW EXECUTE FUNCTION batch_guard();
