-- Сохраненная история и завершенные результаты доступны только для чтения.
CREATE FUNCTION pathologic_immutable ()
    RETURNS trigger
    LANGUAGE plpgsql
    AS $$
BEGIN
    RAISE EXCEPTION 'Запись истории не изменяется и не удаляется';
END
$$;

CREATE TRIGGER pathologic_keep_history
    BEFORE UPDATE OR DELETE ON pathologic_assessment
    FOR EACH ROW
    EXECUTE FUNCTION pathologic_immutable ();

CREATE TRIGGER pathologic_keep_history
    BEFORE UPDATE OR DELETE ON pathologic_order_version
    FOR EACH ROW
    EXECUTE FUNCTION pathologic_immutable ();

CREATE TRIGGER pathologic_keep_history
    BEFORE UPDATE OR DELETE ON pathologic_stock_movement
    FOR EACH ROW
    EXECUTE FUNCTION pathologic_immutable ();

CREATE TRIGGER pathologic_keep_history
    BEFORE UPDATE OR DELETE ON pathologic_sample
    FOR EACH ROW
    EXECUTE FUNCTION pathologic_immutable ();

CREATE TRIGGER pathologic_keep_history
    BEFORE UPDATE OR DELETE ON pathologic_audit_log
    FOR EACH ROW
    EXECUTE FUNCTION pathologic_immutable ();

CREATE TRIGGER pathologic_keep_result
    BEFORE UPDATE OR DELETE ON pathologic_medical_visit
    FOR EACH ROW
    WHEN (OLD.status = 'completed')
    EXECUTE FUNCTION pathologic_immutable ();

CREATE TRIGGER pathologic_keep_result
    BEFORE UPDATE OR DELETE ON pathologic_experiment
    FOR EACH ROW
    WHEN (OLD.result IS NOT NULL)
    EXECUTE FUNCTION pathologic_immutable ();

CREATE TRIGGER pathologic_keep_result
    BEFORE UPDATE OR DELETE ON pathologic_meat_batch
    FOR EACH ROW
    WHEN (OLD.inspection_status IS NOT NULL)
    EXECUTE FUNCTION pathologic_immutable ();

CREATE FUNCTION pathologic_touch_updated_at ()
    RETURNS trigger
    LANGUAGE plpgsql
    AS $$
BEGIN
    NEW.updated_at := clock_timestamp();
    RETURN NEW;
END
$$;

CREATE TRIGGER pathologic_touch_updated
    BEFORE UPDATE ON pathologic_app_user
    FOR EACH ROW
    EXECUTE FUNCTION pathologic_touch_updated_at ();

CREATE TRIGGER pathologic_touch_updated
    BEFORE UPDATE ON pathologic_quarantine_order
    FOR EACH ROW
    EXECUTE FUNCTION pathologic_touch_updated_at ();

CREATE TRIGGER pathologic_touch_updated
    BEFORE UPDATE ON pathologic_resource_request
    FOR EACH ROW
    EXECUTE FUNCTION pathologic_touch_updated_at ();

CREATE TRIGGER pathologic_touch_updated
    BEFORE UPDATE ON pathologic_courier_trip
    FOR EACH ROW
    EXECUTE FUNCTION pathologic_touch_updated_at ();

CREATE TRIGGER pathologic_touch_updated
    BEFORE UPDATE ON pathologic_trip_item
    FOR EACH ROW
    EXECUTE FUNCTION pathologic_touch_updated_at ();

CREATE TRIGGER pathologic_touch_updated
    BEFORE UPDATE ON pathologic_meat_batch
    FOR EACH ROW
    EXECUTE FUNCTION pathologic_touch_updated_at ();

CREATE TRIGGER pathologic_touch_updated
    BEFORE UPDATE ON pathologic_medical_visit
    FOR EACH ROW
    EXECUTE FUNCTION pathologic_touch_updated_at ();

CREATE TRIGGER pathologic_touch_updated
    BEFORE UPDATE ON pathologic_expedition
    FOR EACH ROW
    EXECUTE FUNCTION pathologic_touch_updated_at ();

CREATE TRIGGER pathologic_touch_updated
    BEFORE UPDATE ON pathologic_experiment
    FOR EACH ROW
    EXECUTE FUNCTION pathologic_touch_updated_at ();

CREATE TRIGGER pathologic_touch_updated
    BEFORE UPDATE ON pathologic_relocation
    FOR EACH ROW
    EXECUTE FUNCTION pathologic_touch_updated_at ();

-- Разрешение действует для исходного района и сбрасывается при любом изменении района жителя.
CREATE FUNCTION pathologic_reset_exit_permission ()
    RETURNS trigger
    LANGUAGE plpgsql
    AS $$
BEGIN
    IF NEW.district_id IS DISTINCT FROM OLD.district_id THEN
        NEW.exit_allowed := false;
        NEW.permission_reason := NULL;
    END IF;
    RETURN NEW;
END
$$;

CREATE TRIGGER pathologic_reset_permission
    BEFORE UPDATE OF district_id ON pathologic_app_user
    FOR EACH ROW
    EXECUTE FUNCTION pathologic_reset_exit_permission ();

CREATE FUNCTION pathologic_trip_route_guard ()
    RETURNS trigger
    LANGUAGE plpgsql
    AS $$
DECLARE
    target pathologic_warehouse;
    request_district int;
BEGIN
    IF NEW.kind = 'district' AND NEW.request_id IS NOT NULL AND NEW.to_warehouse_id IS NOT NULL THEN
        SELECT
            * INTO STRICT target
        FROM
            pathologic_warehouse
        WHERE
            warehouse_id = NEW.to_warehouse_id FOR SHARE;
        SELECT
            district_id INTO STRICT request_district
        FROM
            pathologic_resource_request
        WHERE
            request_id = NEW.request_id;
        IF target.is_central OR target.district_id <> request_district THEN
            RAISE EXCEPTION 'Нужен нецентральный склад района заявки';
        END IF;
    END IF;
    IF TG_OP = 'UPDATE' AND NEW.kind IS DISTINCT FROM OLD.kind AND EXISTS (
        SELECT
            1
        FROM
            pathologic_trip_item i
            JOIN pathologic_resource_type r USING (resource_type_id)
        WHERE
            i.trip_id = OLD.trip_id AND NEW.kind <> 'district' AND (NEW.kind = 'abattoir') <> r.is_meat) THEN
        RAISE EXCEPTION 'Вид рейса не соответствует грузу';
    END IF;
    RETURN NEW;
END
$$;

CREATE TRIGGER pathologic_check_trip_route
    BEFORE INSERT OR UPDATE ON pathologic_courier_trip
    FOR EACH ROW
    EXECUTE FUNCTION pathologic_trip_route_guard ();

CREATE FUNCTION pathologic_warehouse_route_guard ()
    RETURNS trigger
    LANGUAGE plpgsql
    AS $$
BEGIN
    IF EXISTS (
        SELECT
            1
        FROM
            pathologic_courier_trip t
            JOIN pathologic_resource_request r USING (request_id)
        WHERE
            t.to_warehouse_id = OLD.warehouse_id
            AND (NEW.is_central
                OR NEW.district_id <> r.district_id)) THEN
    RAISE EXCEPTION 'Изменение склада нарушает маршрут рейса';
END IF;
    RETURN NEW;
END
$$;

CREATE TRIGGER pathologic_check_warehouse_route
    BEFORE UPDATE OF district_id,
    is_central ON pathologic_warehouse
    FOR EACH ROW
    EXECUTE FUNCTION pathologic_warehouse_route_guard ();

-- Проведенный груз нельзя менять, иначе сохраненные движения перестанут соответствовать рейсу.
CREATE FUNCTION pathologic_trip_item_guard ()
    RETURNS trigger
    LANGUAGE plpgsql
    AS $$
DECLARE
    trip_key int;
    t pathologic_courier_trip;
    meat boolean;
BEGIN
    IF TG_OP <> 'INSERT' AND EXISTS (
        SELECT
            1
        FROM
            pathologic_stock_movement
        WHERE
            trip_id = OLD.trip_id AND resource_type_id = OLD.resource_type_id) THEN
        RAISE EXCEPTION 'Проведенный груз не изменяется и не удаляется';
    END IF;
    IF TG_OP = 'DELETE' THEN
        RETURN OLD;
    END IF;
    trip_key := NEW.trip_id;
    SELECT
        * INTO STRICT t
    FROM
        pathologic_courier_trip
    WHERE
        trip_id = trip_key
    FOR UPDATE;
    SELECT
        is_meat INTO STRICT meat
    FROM
        pathologic_resource_type
    WHERE
        resource_type_id = NEW.resource_type_id;
    IF t.kind <> 'district' AND (t.kind = 'abattoir') <> meat THEN
        RAISE EXCEPTION 'Вид рейса не соответствует грузу';
    END IF;
    IF EXISTS (
        SELECT
            1
        FROM
            pathologic_stock_movement
        WHERE
            trip_id = trip_key
            AND resource_type_id = NEW.resource_type_id) THEN
    RAISE EXCEPTION 'Проведенный груз не изменяется и не удаляется';
END IF;
    RETURN NEW;
END
$$;

CREATE TRIGGER pathologic_check_trip_item
    BEFORE INSERT OR UPDATE OR DELETE ON pathologic_trip_item
    FOR EACH ROW
    EXECUTE FUNCTION pathologic_trip_item_guard ();

-- Сумма партий ограничена фактическим грузом, а проведенная приемка защищает партии от изменения.
CREATE FUNCTION pathologic_batch_guard ()
    RETURNS trigger
    LANGUAGE plpgsql
    AS $$
DECLARE
    t pathologic_courier_trip;
    received numeric;
BEGIN
    SELECT
        * INTO STRICT t
    FROM
        pathologic_courier_trip
    WHERE
        trip_id = NEW.trip_id
    FOR UPDATE;
    SELECT
        actual_quantity INTO STRICT received
    FROM
        pathologic_trip_item
    WHERE
        trip_id = NEW.trip_id
        AND resource_type_id = NEW.resource_type_id;
    IF t.kind <> 'abattoir' OR t.status <> 'returned' OR received IS NULL OR NOT (
        SELECT
            is_meat
        FROM
            pathologic_resource_type
        WHERE
            resource_type_id = NEW.resource_type_id) OR EXISTS (
    SELECT
        1
    FROM
        pathologic_stock_movement
    WHERE
        trip_id = NEW.trip_id AND resource_type_id = NEW.resource_type_id) THEN
        RAISE EXCEPTION 'Партии регистрируются до приемки возвращенного рейса';
    END IF;
    IF NEW.quantity + (
        SELECT
            coalesce(sum(quantity), 0)
        FROM
            pathologic_meat_batch
        WHERE
            trip_id = NEW.trip_id AND resource_type_id = NEW.resource_type_id AND batch_id <> NEW.batch_id) > received THEN
        RAISE EXCEPTION 'Количество партий превышает полученный груз';
    END IF;
    RETURN NEW;
END
$$;

CREATE TRIGGER pathologic_check_batch
    BEFORE INSERT OR UPDATE ON pathologic_meat_batch
    FOR EACH ROW
    EXECUTE FUNCTION pathologic_batch_guard ();

-- Строка склада блокируется до расчета остатка, поэтому параллельные выдачи не расходуют один запас дважды.
CREATE FUNCTION pathologic_stock_guard ()
    RETURNS trigger
    LANGUAGE plpgsql
    AS $$
DECLARE
    t pathologic_courier_trip;
    i pathologic_trip_item;
    w pathologic_warehouse;
    allowed numeric;
BEGIN
    SELECT
        * INTO STRICT t
    FROM
        pathologic_courier_trip
    WHERE
        trip_id = NEW.trip_id
    FOR UPDATE;
    SELECT
        * INTO STRICT i
    FROM
        pathologic_trip_item
    WHERE
        trip_id = NEW.trip_id
        AND resource_type_id = NEW.resource_type_id;
    SELECT
        * INTO STRICT w
    FROM
        pathologic_warehouse
    WHERE
        warehouse_id = NEW.warehouse_id
    FOR UPDATE;
    IF NEW.operation = 'receipt' THEN
        IF t.kind = 'district' OR t.status <> 'returned' OR NOT w.is_central THEN
            RAISE EXCEPTION 'Приемка возможна на центральный склад после возвращения';
        END IF;
        allowed := i.actual_quantity;
        IF t.kind = 'abattoir' THEN
            SELECT
                sum(quantity) FILTER (WHERE inspection_status = 'approved') INTO allowed
            FROM
                pathologic_meat_batch
            WHERE
                trip_id = NEW.trip_id
                AND resource_type_id = NEW.resource_type_id
            HAVING
                sum(quantity) = i.actual_quantity
                AND count(*) = count(inspection_status);
            IF NOT FOUND THEN
                RAISE EXCEPTION 'Все партии должны быть учтены и проверены';
            END IF;
        END IF;
    ELSIF NEW.operation = 'dispatch' THEN
        IF t.kind <> 'district' OR t.status NOT IN ('accepted', 'in_transit') OR NOT w.is_central THEN
            RAISE EXCEPTION 'Выдача возможна с центрального склада для доставки';
        END IF;
        allowed := - i.planned_quantity;
    ELSIF NEW.operation = 'delivery' THEN
        IF t.kind <> 'district' OR t.status <> 'in_transit' OR w.warehouse_id IS DISTINCT FROM t.to_warehouse_id THEN
            RAISE EXCEPTION 'Неверный склад или состояние доставки';
        END IF;
        SELECT
            - quantity INTO allowed
        FROM
            pathologic_stock_movement
        WHERE
            trip_id = NEW.trip_id
            AND resource_type_id = NEW.resource_type_id
            AND operation = 'dispatch';
    END IF;
    IF allowed IS NULL OR NEW.quantity IS DISTINCT FROM allowed THEN
        RAISE EXCEPTION 'Движение не соответствует грузу';
    END IF;
    IF NEW.quantity + coalesce((
        SELECT
            quantity
        FROM pathologic_stock
        WHERE
            warehouse_id = NEW.warehouse_id AND resource_type_id = NEW.resource_type_id), 0) < 0 THEN
        RAISE EXCEPTION 'Недостаточно ресурса';
    END IF;
    RETURN NEW;
END
$$;

CREATE TRIGGER pathologic_check_stock
    BEFORE INSERT ON pathologic_stock_movement
    FOR EACH ROW
    EXECUTE FUNCTION pathologic_stock_guard ();

-- Уведомление пациенту и аудит создаются в транзакции самого изменения приема.
CREATE FUNCTION pathologic_notify_visit ()
    RETURNS trigger
    LANGUAGE plpgsql
    AS $$
BEGIN
    INSERT INTO pathologic_notification (user_id, visit_id, message)
        VALUES (NEW.patient_id, NEW.visit_id, CASE WHEN NEW.status = 'completed' THEN
                'Опубликован результат осмотра'
            WHEN NEW.status = 'cancelled' THEN
                'Прием отменен'
            WHEN TG_OP = 'INSERT' THEN
                'Назначен прием'
            ELSE
                'Запись на прием изменена'
            END);
    INSERT INTO pathologic_audit_log (user_id, table_name, operation, record_key)
        VALUES (NEW.doctor_id, 'medical_visit', TG_OP, NEW.visit_id::text);
    RETURN NEW;
END
$$;

CREATE TRIGGER pathologic_visit_notification
    AFTER INSERT OR UPDATE OF patient_id,
    doctor_id,
    scheduled_at,
    status,
    symptoms,
    health_state,
    prescription,
    examined_at ON pathologic_medical_visit
    FOR EACH ROW
    EXECUTE FUNCTION pathologic_notify_visit ();

