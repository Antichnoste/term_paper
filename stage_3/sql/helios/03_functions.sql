-- Проверяем последнюю оценку и атомарно сохраняем версию приказа, уведомления и аудит.
CREATE FUNCTION pathologic_change_quarantine (p_district int, p_assessment int, p_action text, p_text text, p_reason text, p_author int)
    RETURNS int
    LANGUAGE plpgsql
    AS $$
DECLARE
    a pathologic_assessment;
    q int;
    v int;
BEGIN
    PERFORM
        1
    FROM
        pathologic_district
    WHERE
        district_id = p_district
    FOR UPDATE;
    SELECT
        * INTO STRICT a
    FROM
        pathologic_assessment
    WHERE
        district_id = p_district
    ORDER BY
        created_at DESC,
        assessment_id DESC
    LIMIT 1;
    IF a.assessment_id IS DISTINCT FROM p_assessment OR (a.recommendation = 'clear') <> (p_action = 'close') THEN
        RAISE EXCEPTION 'Нужна актуальная рекомендация врача';
    END IF;
    IF p_action = 'create' THEN
        INSERT INTO pathologic_quarantine_order (district_id)
            VALUES (p_district)
        RETURNING
            order_id INTO q;
    ELSE
        SELECT
            order_id INTO STRICT q
        FROM
            pathologic_quarantine_order
        WHERE
            district_id = p_district
            AND status = 'active';
    END IF;
    INSERT INTO pathologic_order_version (order_id, number, assessment_id, author_id, action, restrictions, reason)
    SELECT
        q,
        coalesce(max(number), 0) + 1,
        p_assessment,
        p_author,
        p_action,
        p_text,
        p_reason
    FROM
        pathologic_order_version
    WHERE
        order_id = q
    RETURNING
        version_id INTO v;
    IF p_action = 'close' THEN
        UPDATE
            pathologic_quarantine_order
        SET
            status = 'closed'
        WHERE
            order_id = q;
    ELSIF p_action = 'change' THEN
        UPDATE
            pathologic_quarantine_order
        SET
            status = status
        WHERE
            order_id = q;
    END IF;
    INSERT INTO pathologic_notification (user_id, version_id, message)
    SELECT
        user_id,
        v,
        CASE p_action
        WHEN 'create' THEN
            'В районе введен карантин'
        WHEN 'change' THEN
            'Ограничения карантина изменены'
        ELSE
            'Карантин в районе снят'
        END
    FROM
        pathologic_app_user
    WHERE
        district_id = p_district;
    INSERT INTO pathologic_audit_log (user_id, table_name, operation, record_key)
        VALUES (p_author, 'order_version', 'INSERT', v::text);
    RETURN v;
END
$$;

-- Блокируем рейс и склад: весь груз списывается целиком либо откатывается при нехватке любой позиции.
CREATE PROCEDURE pathologic_dispatch_delivery (p_trip int, p_author int)
LANGUAGE plpgsql
AS $$
DECLARE
    t pathologic_courier_trip;
    req pathologic_resource_request;
    target pathologic_warehouse;
    central int;
BEGIN
    SELECT
        * INTO STRICT t
    FROM
        pathologic_courier_trip
    WHERE
        trip_id = p_trip
        AND kind = 'district'
        AND status = 'accepted'
    FOR UPDATE;
    SELECT
        * INTO STRICT req
    FROM
        pathologic_resource_request
    WHERE
        request_id = t.request_id
    FOR UPDATE;
    IF req.status <> 'assigned' THEN
        RAISE EXCEPTION 'Заявка не готова к отправлению';
    END IF;
    SELECT
        * INTO STRICT target
    FROM
        pathologic_warehouse
    WHERE
        warehouse_id = t.to_warehouse_id FOR SHARE;
    IF target.is_central OR target.district_id <> req.district_id THEN
        RAISE EXCEPTION 'Нужен нецентральный склад района заявки';
    END IF;
    IF NOT EXISTS (
        SELECT
            1
        FROM
            pathologic_trip_item
        WHERE
            trip_id = p_trip) THEN
    RAISE EXCEPTION 'Груз не указан';
END IF;
    IF EXISTS (
        SELECT
            1
        FROM (
            SELECT
                *
            FROM
                pathologic_request_item
            WHERE
                request_id = req.request_id) r
        FULL JOIN (
            SELECT
                *
            FROM
                pathologic_trip_item
            WHERE
                trip_id = p_trip) i USING (resource_type_id)
WHERE
    r.quantity IS DISTINCT FROM i.planned_quantity) THEN
RAISE EXCEPTION 'Груз не соответствует заявке';
END IF;
    SELECT
        warehouse_id INTO STRICT central
    FROM
        pathologic_warehouse
    WHERE
        is_central
    FOR UPDATE;
    INSERT INTO pathologic_stock_movement (warehouse_id, trip_id, resource_type_id, operation, quantity, author_id)
    SELECT
        central,
        p_trip,
        resource_type_id,
        'dispatch',
        - planned_quantity,
        p_author
    FROM
        pathologic_trip_item
    WHERE
        trip_id = p_trip
    ORDER BY
        resource_type_id;
    UPDATE
        pathologic_courier_trip
    SET
        status = 'in_transit'
    WHERE
        trip_id = p_trip;
    UPDATE
        pathologic_resource_request
    SET
        status = 'in_transit'
    WHERE
        request_id = req.request_id;
    INSERT INTO pathologic_audit_log (user_id, table_name, operation, record_key)
        VALUES (p_author, 'courier_trip', 'DISPATCH', p_trip::text);
END
$$;

-- Возврат сохраняет фактический груз; доставка зачисляет ранее выданный груз только на выбранный склад.
CREATE PROCEDURE pathologic_finish_trip (p_trip int, p_confirmation text, p_author int)
LANGUAGE plpgsql
AS $$
DECLARE
    t pathologic_courier_trip;
BEGIN
    SELECT
        * INTO STRICT t
    FROM
        pathologic_courier_trip
    WHERE
        trip_id = p_trip
        AND status = 'in_transit'
    FOR UPDATE;
    IF t.kind = 'district' THEN
        INSERT INTO pathologic_stock_movement (warehouse_id, trip_id, resource_type_id, operation, quantity, author_id)
        SELECT
            t.to_warehouse_id,
            p_trip,
            resource_type_id,
            'delivery',
            - quantity,
            p_author
        FROM
            pathologic_stock_movement
        WHERE
            trip_id = p_trip
            AND operation = 'dispatch'
        ORDER BY
            resource_type_id;
        IF NOT FOUND THEN
            RAISE EXCEPTION 'Нет переданного груза';
        END IF;
        UPDATE
            pathologic_resource_request
        SET
            status = 'delivered'
        WHERE
            request_id = t.request_id;
        UPDATE
            pathologic_courier_trip
        SET
            status = 'delivered',
            result = p_confirmation
        WHERE
            trip_id = p_trip;
    ELSE
        IF NOT EXISTS (
            SELECT
                1
            FROM
                pathologic_trip_item
            WHERE
                trip_id = p_trip)
            OR EXISTS (
                SELECT
                    1
                FROM
                    pathologic_trip_item
                WHERE
                    trip_id = p_trip
                    AND actual_quantity IS NULL) THEN
            RAISE EXCEPTION 'Полученный груз не указан';
    END IF;
    UPDATE
        pathologic_courier_trip
    SET
        status = 'returned',
        result = p_confirmation
    WHERE
        trip_id = p_trip;
END IF;
INSERT INTO pathologic_audit_log (user_id, table_name, operation, record_key)
    VALUES (p_author, 'courier_trip', 'FINISH', p_trip::text);
END
$$;

-- Приемка однократна. Для мяса сначала проверяем все партии и учитываем только допущенное количество.
CREATE FUNCTION pathologic_receive_resource (p_trip int, p_resource int, p_author int)
    RETURNS int
    LANGUAGE plpgsql
    AS $$
DECLARE
    source text;
    received numeric;
    accepted numeric;
    central int;
    movement int;
BEGIN
    SELECT
        kind INTO STRICT source
    FROM
        pathologic_courier_trip
    WHERE
        trip_id = p_trip
        AND kind <> 'district'
        AND status = 'returned'
    FOR UPDATE;
    SELECT
        i.actual_quantity INTO STRICT received
    FROM
        pathologic_trip_item i
        JOIN pathologic_resource_type r USING (resource_type_id)
    WHERE
        i.trip_id = p_trip
        AND r.resource_type_id = p_resource
        AND (source = 'abattoir') = r.is_meat;
    accepted := received;
    IF source = 'abattoir' THEN
        SELECT
            sum(quantity) FILTER (WHERE inspection_status = 'approved') INTO accepted
        FROM
            pathologic_meat_batch
        WHERE
            trip_id = p_trip
            AND resource_type_id = p_resource
        HAVING
            sum(quantity) = received
            AND count(*) = count(inspection_status);
        IF NOT FOUND THEN
            RAISE EXCEPTION 'Все партии должны быть учтены и проверены';
        END IF;
    END IF;
    IF coalesce(accepted, 0) <= 0 THEN
        RAISE EXCEPTION 'Нет ресурсов для приемки';
    END IF;
    SELECT
        warehouse_id INTO STRICT central
    FROM
        pathologic_warehouse
    WHERE
        is_central
    FOR UPDATE;
    INSERT INTO pathologic_stock_movement (warehouse_id, trip_id, resource_type_id, operation, quantity, author_id)
        VALUES (central, p_trip, p_resource, 'receipt', accepted, p_author)
    RETURNING
        movement_id INTO movement;
    INSERT INTO pathologic_audit_log (user_id, table_name, operation, record_key)
        VALUES (p_author, 'stock_movement', 'INSERT', movement::text);
    RETURN movement;
END
$$;

-- Отчет и образцы сохраняются вместе. Пустой массив означает экспедицию без находок.
CREATE PROCEDURE pathologic_finish_expedition (p_expedition int, p_report text, p_labels text[])
LANGUAGE plpgsql
AS $$
DECLARE
    author int;
BEGIN
    UPDATE
        pathologic_expedition
    SET
        status = 'completed',
        report = p_report
    WHERE
        expedition_id = p_expedition
        AND status = 'in_progress'
    RETURNING
        coordinator_id INTO author;
    IF NOT FOUND THEN
        RAISE EXCEPTION 'Экспедиция еще не отправлена или уже завершена';
    END IF;
    INSERT INTO pathologic_sample (expedition_id, label)
    SELECT
        p_expedition,
        unnest(coalesce(p_labels, ARRAY[]::text[]));
    INSERT INTO pathologic_audit_log (user_id, table_name, operation, record_key)
        VALUES (author, 'expedition', 'FINISH', p_expedition::text);
END
$$;

-- Проверяем здоровье, район назначения и разрешение на выход; при успехе меняем район и сбрасываем допуск.
CREATE PROCEDURE pathologic_complete_relocation (p_relocation int)
LANGUAGE plpgsql
AS $$
DECLARE
    r pathologic_relocation;
    resident pathologic_app_user;
    health text;
BEGIN
    SELECT
        * INTO STRICT r
    FROM
        pathologic_relocation
    WHERE
        relocation_id = p_relocation
        AND status = 'planned'
    FOR UPDATE;
    SELECT
        * INTO STRICT resident
    FROM
        pathologic_app_user
    WHERE
        user_id = r.resident_id
    FOR UPDATE;
    IF resident.district_id <> r.from_district_id THEN
        RAISE EXCEPTION 'Исходный район уже изменился';
    END IF;
    PERFORM
        1
    FROM
        pathologic_district
    WHERE
        district_id IN (r.from_district_id, r.to_district_id)
    ORDER BY
        district_id
    FOR UPDATE;
    SELECT
        health_state INTO health
    FROM
        pathologic_medical_visit
    WHERE
        patient_id = r.resident_id
        AND status = 'completed'
    ORDER BY
        examined_at DESC,
        visit_id DESC
    LIMIT 1;
    IF health IS DISTINCT FROM 'healthy' OR (
        SELECT
            state
        FROM
            pathologic_assessment
        WHERE
            district_id = r.to_district_id
        ORDER BY
            created_at DESC,
            assessment_id DESC
        LIMIT 1) IS DISTINCT FROM 'safe' OR EXISTS (
SELECT
    1
FROM
    pathologic_quarantine_order
WHERE
    district_id = r.to_district_id AND status = 'active') THEN
        RAISE EXCEPTION 'Последний осмотр не подтверждает здоровье или район назначения небезопасен';
    END IF;
    IF EXISTS (
        SELECT
            1
        FROM
            pathologic_quarantine_order
        WHERE
            district_id = r.from_district_id
            AND status = 'active')
        AND NOT resident.exit_allowed THEN
        RAISE EXCEPTION 'Нужно разрешение на выход из карантина';
END IF;
    UPDATE
        pathologic_app_user
    SET
        district_id = r.to_district_id
    WHERE
        user_id = r.resident_id;
    UPDATE
        pathologic_relocation
    SET
        status = 'completed'
    WHERE
        relocation_id = p_relocation;
    INSERT INTO pathologic_audit_log (user_id, table_name, operation, record_key)
        VALUES (r.coordinator_id, 'relocation', 'FINISH', p_relocation::text);
END
$$;

-- Публичные сведения ограничены районом, карантином и действующими ограничениями.
CREATE VIEW pathologic_public_map AS
SELECT
    d.district_id,
    d.name,
    o.order_id IS NOT NULL AS quarantine,
    (
        SELECT
            restrictions
        FROM
            pathologic_order_version
        WHERE
            order_id = o.order_id
        ORDER BY
            number DESC
        LIMIT 1) AS restrictions
FROM
    pathologic_district d
    LEFT JOIN pathologic_quarantine_order o ON o.district_id = d.district_id
        AND o.status = 'active';

