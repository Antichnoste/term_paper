CREATE TABLE pathologic_district (
    district_id serial PRIMARY KEY,
    name text NOT NULL UNIQUE
);

CREATE TABLE pathologic_app_user (
    user_id serial PRIMARY KEY,
    login text NOT NULL UNIQUE,
    password_hash text NOT NULL,
    name text NOT NULL,
    role text NOT NULL,
    role_version int NOT NULL DEFAULT 0,
    district_id int NOT NULL REFERENCES pathologic_district,
    exit_allowed boolean NOT NULL DEFAULT false,
    permission_reason text,
    updated_at timestamptz NOT NULL DEFAULT clock_timestamp(),
    CHECK (role IN ('resident', 'coordinator', 'doctor', 'storekeeper', 'courier', 'admin')),
    CHECK ((exit_allowed AND nullif (btrim(permission_reason), '') IS NOT NULL) OR (NOT exit_allowed AND permission_reason IS NULL))
);

CREATE TABLE pathologic_remembered_login (
    token_hash bytea PRIMARY KEY,
    user_id int NOT NULL REFERENCES pathologic_app_user ON DELETE CASCADE,
    role_version int NOT NULL,
    expires_at timestamptz NOT NULL
);

CREATE TABLE pathologic_assessment (
    assessment_id serial PRIMARY KEY,
    district_id int NOT NULL REFERENCES pathologic_district,
    doctor_id int NOT NULL REFERENCES pathologic_app_user,
    state text NOT NULL,
    recommendation text NOT NULL,
    reason text NOT NULL,
    created_at timestamptz NOT NULL DEFAULT clock_timestamp(),
    CHECK (state IN ('safe', 'infected', 'recovering')),
    CHECK (recommendation IN ('quarantine', 'clear')),
    CHECK (btrim(reason) <> '')
);

CREATE TABLE pathologic_quarantine_order (
    order_id serial PRIMARY KEY,
    district_id int NOT NULL REFERENCES pathologic_district,
    status text NOT NULL DEFAULT 'active',
    updated_at timestamptz NOT NULL DEFAULT clock_timestamp(),
    CHECK (status IN ('active', 'closed'))
);

CREATE TABLE pathologic_order_version (
    version_id serial PRIMARY KEY,
    order_id int NOT NULL REFERENCES pathologic_quarantine_order,
    number int NOT NULL,
    assessment_id int NOT NULL UNIQUE REFERENCES pathologic_assessment,
    author_id int NOT NULL REFERENCES pathologic_app_user,
    action text NOT NULL,
    restrictions text NOT NULL,
    reason text NOT NULL,
    created_at timestamptz NOT NULL DEFAULT clock_timestamp(),
    UNIQUE (order_id, number),
    CHECK (number > 0),
    CHECK (action IN ('create', 'change', 'close')),
    CHECK (btrim(restrictions) <> ''),
    CHECK (btrim(reason) <> '')
);

CREATE TABLE pathologic_resource_type (
    resource_type_id serial PRIMARY KEY,
    name text NOT NULL UNIQUE,
    unit text NOT NULL,
    is_meat boolean NOT NULL DEFAULT false
);

CREATE TABLE pathologic_warehouse (
    warehouse_id serial PRIMARY KEY,
    name text NOT NULL UNIQUE,
    district_id int NOT NULL REFERENCES pathologic_district,
    is_central boolean NOT NULL DEFAULT false
);

CREATE TABLE pathologic_resource_request (
    request_id serial PRIMARY KEY,
    district_id int NOT NULL REFERENCES pathologic_district,
    requester_id int NOT NULL REFERENCES pathologic_app_user,
    reason text NOT NULL,
    status text NOT NULL DEFAULT 'new',
    rejection_reason text,
    created_at timestamptz NOT NULL DEFAULT clock_timestamp(),
    updated_at timestamptz NOT NULL DEFAULT clock_timestamp(),
    CHECK (btrim(reason) <> ''),
    CHECK (status IN ('new', 'assigned', 'in_transit', 'delivered', 'rejected')),
    CHECK (status <> 'rejected' OR nullif (btrim(rejection_reason), '') IS NOT NULL)
);

CREATE TABLE pathologic_request_item (
    request_id int NOT NULL REFERENCES pathologic_resource_request,
    resource_type_id int NOT NULL REFERENCES pathologic_resource_type,
    quantity numeric(12, 3) NOT NULL,
    PRIMARY KEY (request_id, resource_type_id),
    CHECK (quantity > 0)
);

CREATE TABLE pathologic_courier_trip (
    trip_id serial PRIMARY KEY,
    kind text NOT NULL,
    pickup_point text NOT NULL,
    courier_id int NOT NULL REFERENCES pathologic_app_user,
    coordinator_id int NOT NULL REFERENCES pathologic_app_user,
    request_id int REFERENCES pathologic_resource_request,
    to_warehouse_id int REFERENCES pathologic_warehouse,
    status text NOT NULL DEFAULT 'planned',
    result text,
    created_at timestamptz NOT NULL DEFAULT clock_timestamp(),
    updated_at timestamptz NOT NULL DEFAULT clock_timestamp(),
    CHECK (kind IN ('station', 'abattoir', 'district')),
    CHECK (btrim(pickup_point) <> ''),
    CHECK (status IN ('planned', 'accepted', 'in_transit', 'returned', 'delivered', 'cancelled', 'lost')),
    CHECK ((kind = 'district' AND request_id IS NOT NULL AND to_warehouse_id IS NOT NULL) OR (kind <> 'district' AND request_id IS NULL AND to_warehouse_id IS NULL)),
    CHECK (status <> 'returned' OR kind <> 'district'),
    CHECK (status <> 'delivered' OR kind = 'district'),
    CHECK (status NOT IN ('returned', 'delivered', 'cancelled', 'lost') OR nullif (btrim(result), '') IS NOT NULL)
);

CREATE TABLE pathologic_trip_item (
    trip_id int NOT NULL REFERENCES pathologic_courier_trip,
    resource_type_id int NOT NULL REFERENCES pathologic_resource_type,
    planned_quantity numeric(12, 3) NOT NULL,
    actual_quantity numeric(12, 3),
    updated_at timestamptz NOT NULL DEFAULT clock_timestamp(),
    PRIMARY KEY (trip_id, resource_type_id),
    CHECK (planned_quantity > 0),
    CHECK (actual_quantity >= 0)
);

CREATE TABLE pathologic_meat_batch (
    batch_id serial PRIMARY KEY,
    trip_id int NOT NULL,
    resource_type_id int NOT NULL,
    batch_number text NOT NULL UNIQUE,
    quantity numeric(12, 3) NOT NULL,
    inspected_by int REFERENCES pathologic_app_user,
    inspection_status text,
    conclusion text,
    updated_at timestamptz NOT NULL DEFAULT clock_timestamp(),
    FOREIGN KEY (trip_id, resource_type_id) REFERENCES pathologic_trip_item (trip_id, resource_type_id),
    CHECK (btrim(batch_number) <> ''),
    CHECK (quantity > 0),
    CHECK (inspection_status IN ('approved', 'rejected')),
    CHECK ((inspected_by IS NULL AND inspection_status IS NULL AND conclusion IS NULL) OR (inspected_by IS NOT NULL AND inspection_status IS NOT NULL AND nullif (btrim(conclusion), '') IS NOT NULL))
);

CREATE TABLE pathologic_stock_movement (
    movement_id serial PRIMARY KEY,
    warehouse_id int NOT NULL REFERENCES pathologic_warehouse,
    trip_id int NOT NULL,
    resource_type_id int NOT NULL,
    operation text NOT NULL,
    quantity numeric(12, 3) NOT NULL,
    author_id int NOT NULL REFERENCES pathologic_app_user,
    created_at timestamptz NOT NULL DEFAULT clock_timestamp(),
    FOREIGN KEY (trip_id, resource_type_id) REFERENCES pathologic_trip_item (trip_id, resource_type_id),
    UNIQUE (trip_id, resource_type_id, operation),
    CHECK (operation IN ('receipt', 'dispatch', 'delivery')),
    CHECK ((operation = 'dispatch' AND quantity < 0) OR (operation IN ('receipt', 'delivery') AND quantity > 0))
);

CREATE TABLE pathologic_medical_visit (
    visit_id serial PRIMARY KEY,
    patient_id int NOT NULL REFERENCES pathologic_app_user,
    doctor_id int NOT NULL REFERENCES pathologic_app_user,
    scheduled_at timestamptz NOT NULL,
    status text NOT NULL DEFAULT 'scheduled',
    symptoms text,
    health_state text,
    prescription text,
    examined_at timestamptz,
    updated_at timestamptz NOT NULL DEFAULT clock_timestamp(),
    CHECK (status IN ('scheduled', 'completed', 'cancelled')),
    CHECK (health_state IN ('healthy', 'suspected', 'ill')),
    CHECK ((status = 'completed' AND symptoms IS NOT NULL AND health_state IS NOT NULL AND nullif (btrim(prescription), '') IS NOT NULL AND examined_at IS NOT NULL) OR (status <> 'completed' AND symptoms IS NULL AND health_state IS NULL AND prescription IS NULL AND examined_at IS NULL))
);

CREATE TABLE pathologic_notification (
    notification_id serial PRIMARY KEY,
    user_id int NOT NULL REFERENCES pathologic_app_user,
    version_id int REFERENCES pathologic_order_version,
    visit_id int REFERENCES pathologic_medical_visit,
    message text NOT NULL,
    created_at timestamptz NOT NULL DEFAULT clock_timestamp(),
    read_at timestamptz,
    CHECK ((version_id IS NOT NULL) <> (visit_id IS NOT NULL))
);

CREATE TABLE pathologic_expedition (
    expedition_id serial PRIMARY KEY,
    district_id int NOT NULL REFERENCES pathologic_district,
    requester_id int REFERENCES pathologic_app_user,
    coordinator_id int REFERENCES pathologic_app_user,
    responsible_id int REFERENCES pathologic_app_user,
    goal text NOT NULL,
    status text NOT NULL DEFAULT 'planned',
    report text,
    updated_at timestamptz NOT NULL DEFAULT clock_timestamp(),
    CHECK (btrim(goal) <> ''),
    CHECK (status IN ('requested', 'rejected', 'planned', 'in_progress', 'completed', 'cancelled')),
    CHECK (CASE status
        WHEN 'requested' THEN requester_id IS NOT NULL AND coordinator_id IS NULL AND responsible_id IS NULL
        WHEN 'rejected' THEN requester_id IS NOT NULL AND coordinator_id IS NOT NULL AND responsible_id IS NULL
        ELSE coordinator_id IS NOT NULL AND responsible_id IS NOT NULL
    END),
    CHECK (status <> 'completed' OR nullif (btrim(report), '') IS NOT NULL)
);

CREATE TABLE pathologic_sample (
    sample_id serial PRIMARY KEY,
    expedition_id int NOT NULL REFERENCES pathologic_expedition,
    label text NOT NULL,
    UNIQUE (expedition_id, label),
    CHECK (btrim(label) <> '')
);

CREATE TABLE pathologic_experiment (
    experiment_id serial PRIMARY KEY,
    sample_id int NOT NULL UNIQUE REFERENCES pathologic_sample,
    doctor_id int NOT NULL REFERENCES pathologic_app_user,
    goal text NOT NULL,
    result text,
    conclusion text,
    updated_at timestamptz NOT NULL DEFAULT clock_timestamp(),
    CHECK (btrim(goal) <> ''),
    CHECK (result IN ('positive', 'negative', 'uncertain')),
    CHECK ((result IS NULL AND conclusion IS NULL) OR (result IS NOT NULL AND nullif (btrim(conclusion), '') IS NOT NULL))
);

CREATE TABLE pathologic_relocation (
    relocation_id serial PRIMARY KEY,
    resident_id int NOT NULL REFERENCES pathologic_app_user,
    from_district_id int NOT NULL REFERENCES pathologic_district,
    to_district_id int NOT NULL REFERENCES pathologic_district,
    coordinator_id int NOT NULL REFERENCES pathologic_app_user,
    reason text NOT NULL,
    status text NOT NULL DEFAULT 'planned',
    result_reason text,
    updated_at timestamptz NOT NULL DEFAULT clock_timestamp(),
    CHECK (from_district_id <> to_district_id),
    CHECK (btrim(reason) <> ''),
    CHECK (status IN ('planned', 'completed', 'cancelled')),
    CHECK (status <> 'cancelled' OR nullif (btrim(result_reason), '') IS NOT NULL)
);

CREATE TABLE pathologic_audit_log (
    log_id serial PRIMARY KEY,
    user_id int NOT NULL REFERENCES pathologic_app_user,
    table_name text NOT NULL,
    operation text NOT NULL,
    record_key text NOT NULL,
    created_at timestamptz NOT NULL DEFAULT clock_timestamp()
);

CREATE UNIQUE INDEX pathologic_one_active_order ON pathologic_quarantine_order (district_id)
WHERE
    status = 'active';

CREATE UNIQUE INDEX pathologic_one_central_warehouse ON pathologic_warehouse (is_central)
WHERE
    is_central;

CREATE UNIQUE INDEX pathologic_one_request_trip ON pathologic_courier_trip (request_id)
WHERE
    status NOT IN ('cancelled', 'lost');

CREATE UNIQUE INDEX pathologic_one_doctor_slot ON pathologic_medical_visit (doctor_id, scheduled_at)
WHERE
    status = 'scheduled';

CREATE UNIQUE INDEX pathologic_one_patient_slot ON pathologic_medical_visit (patient_id, scheduled_at)
WHERE
    status = 'scheduled';

CREATE UNIQUE INDEX pathologic_one_relocation ON pathologic_relocation (resident_id)
WHERE
    status = 'planned';

CREATE VIEW pathologic_stock AS
SELECT
    warehouse_id,
    resource_type_id,
    sum(quantity) AS quantity
FROM
    pathologic_stock_movement
GROUP BY
    warehouse_id,
    resource_type_id;
