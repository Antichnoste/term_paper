BEGIN;
DROP VIEW public_map,stock;
DROP TABLE notification,audit_log,relocation,experiment,sample,expedition,medical_visit,
 stock_movement,meat_batch,trip_item,courier_trip,request_item,resource_request,warehouse,resource,
 order_version,quarantine_order,assessment,app_user,district;
DROP FUNCTION immutable(),stock_guard(),batch_guard(),
 change_quarantine(int,int,text,text,text,int),receive_resource(int,int,int);
DROP PROCEDURE dispatch_delivery(int,int),finish_trip(int,text,int),
 finish_expedition(int,text,text[]),complete_relocation(int);
COMMIT;
