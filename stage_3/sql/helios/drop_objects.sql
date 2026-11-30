-- Удаляет только объекты проекта в текущей схеме search_path.
BEGIN;
DROP VIEW IF EXISTS pathologic_public_map, pathologic_stock;
DROP TABLE IF EXISTS pathologic_notification, pathologic_audit_log, pathologic_relocation, pathologic_experiment, pathologic_sample, pathologic_expedition, pathologic_medical_visit, pathologic_stock_movement, pathologic_meat_batch, pathologic_trip_item, pathologic_courier_trip, pathologic_request_item, pathologic_resource_request, pathologic_warehouse, pathologic_resource_type, pathologic_order_version, pathologic_quarantine_order, pathologic_assessment, pathologic_app_user, pathologic_district;
DROP FUNCTION IF EXISTS pathologic_immutable (), pathologic_touch_updated_at (), pathologic_reset_exit_permission (), pathologic_trip_route_guard (), pathologic_warehouse_route_guard (), pathologic_trip_item_guard (), pathologic_batch_guard (), pathologic_stock_guard (), pathologic_notify_visit (), pathologic_change_quarantine (int, int, text, text, text, int), pathologic_receive_resource (int, int, int);
DROP PROCEDURE IF EXISTS pathologic_dispatch_delivery (int, int), pathologic_finish_trip (int, text, int), pathologic_finish_expedition (int, text, text[]), pathologic_complete_relocation (int);
COMMIT;

