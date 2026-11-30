CREATE INDEX pathologic_users_by_district ON pathologic_app_user (district_id);

CREATE INDEX pathologic_latest_assessment ON pathologic_assessment (district_id, created_at DESC, assessment_id DESC);

CREATE INDEX pathologic_warehouse_resources ON pathologic_stock_movement (warehouse_id, resource_type_id);

CREATE INDEX pathologic_patient_history ON pathologic_medical_visit (patient_id, examined_at DESC, visit_id DESC)
WHERE
    status = 'completed';

CREATE INDEX pathologic_unread_notifications ON pathologic_notification (user_id, created_at DESC, notification_id DESC)
WHERE
    read_at IS NULL;

CREATE INDEX pathologic_courier_queue ON pathologic_courier_trip (courier_id, created_at, trip_id)
WHERE
    status IN ('planned', 'accepted', 'in_transit');

CREATE INDEX pathologic_district_requests ON pathologic_resource_request (district_id, status, created_at);

