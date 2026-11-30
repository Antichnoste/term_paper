-- Удаляет только объекты проекта в текущей схеме search_path.
BEGIN;
DROP VIEW IF EXISTS public_map, stock;
DROP TABLE IF EXISTS notification, audit_log, relocation, experiment, sample, expedition, medical_visit, stock_movement, meat_batch, trip_item, courier_trip, request_item, resource_request, warehouse, resource_type, order_version, quarantine_order, assessment, app_user, district;
DROP FUNCTION IF EXISTS immutable (), touch_updated_at (), reset_exit_permission (), trip_route_guard (), warehouse_route_guard (), trip_item_guard (), batch_guard (), stock_guard (), notify_visit (), change_quarantine (int, int, text, text, text, int), receive_resource (int, int, int);
DROP PROCEDURE IF EXISTS dispatch_delivery (int, int), finish_trip (int, text, int), finish_expedition (int, text, text[]), complete_relocation (int);
COMMIT;

