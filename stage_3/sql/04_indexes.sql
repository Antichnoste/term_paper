CREATE INDEX users_by_district ON app_user (district_id);

CREATE INDEX latest_assessment ON assessment (district_id, created_at DESC, assessment_id DESC);

CREATE INDEX warehouse_resources ON stock_movement (warehouse_id, resource_type_id);

CREATE INDEX patient_history ON medical_visit (patient_id, examined_at DESC, visit_id DESC)
WHERE
    status = 'completed';

CREATE INDEX unread_notifications ON notification (user_id, created_at DESC, notification_id DESC)
WHERE
    read_at IS NULL;

CREATE INDEX courier_queue ON courier_trip (courier_id, created_at, trip_id)
WHERE
    status IN ('planned', 'accepted', 'in_transit');

CREATE INDEX district_requests ON resource_request (district_id, status, created_at);

