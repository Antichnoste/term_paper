package ru.itmo.pathologic.dto;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import ru.itmo.pathologic.entity.*;

/**
 * Выходные DTO и преобразования сущностей. Хеши паролей и ленивые JPA-ссылки в API не передаются.
 */
public final class Views {
    private Views() {}

    public record DistrictView(Integer districtId, String name) {}

    public static DistrictView view(District value) {
        return new DistrictView(value.getDistrictId(), value.getName());
    }

    public record ApplicationUserView(
            Integer userId,
            String login,
            String name,
            String role,
            Integer districtId,
            Boolean exitAllowed,
            String permissionReason,
            OffsetDateTime updatedAt) {}

    public static ApplicationUserView view(ApplicationUser value) {
        return new ApplicationUserView(
                value.getUserId(),
                value.getLogin(),
                value.getName(),
                value.getRole(),
                value.getDistrictId(),
                value.getExitAllowed(),
                value.getPermissionReason(),
                value.getUpdatedAt());
    }

    public record AssessmentView(
            Integer assessmentId,
            Integer districtId,
            Integer doctorId,
            String state,
            String recommendation,
            String reason,
            OffsetDateTime createdAt) {}

    public static AssessmentView view(Assessment value) {
        return new AssessmentView(
                value.getAssessmentId(),
                value.getDistrictId(),
                value.getDoctorId(),
                value.getState(),
                value.getRecommendation(),
                value.getReason(),
                value.getCreatedAt());
    }

    public record QuarantineOrderView(
            Integer orderId, Integer districtId, String status, OffsetDateTime updatedAt) {}

    public static QuarantineOrderView view(QuarantineOrder value) {
        return new QuarantineOrderView(
                value.getOrderId(), value.getDistrictId(), value.getStatus(), value.getUpdatedAt());
    }

    public record OrderVersionView(
            Integer versionId,
            Integer orderId,
            Integer number,
            Integer assessmentId,
            Integer authorId,
            String action,
            String restrictions,
            String reason,
            OffsetDateTime createdAt) {}

    public static OrderVersionView view(OrderVersion value) {
        return new OrderVersionView(
                value.getVersionId(),
                value.getOrderId(),
                value.getNumber(),
                value.getAssessmentId(),
                value.getAuthorId(),
                value.getAction(),
                value.getRestrictions(),
                value.getReason(),
                value.getCreatedAt());
    }

    public record ResourceTypeView(
            Integer resourceTypeId, String name, String unit, Boolean isMeat) {}

    public static ResourceTypeView view(ResourceType value) {
        return new ResourceTypeView(
                value.getResourceTypeId(), value.getName(), value.getUnit(), value.getIsMeat());
    }

    public record WarehouseView(
            Integer warehouseId, String name, Integer districtId, Boolean isCentral) {}

    public static WarehouseView view(Warehouse value) {
        return new WarehouseView(
                value.getWarehouseId(),
                value.getName(),
                value.getDistrictId(),
                value.getIsCentral());
    }

    public record ResourceRequestView(
            Integer requestId,
            Integer districtId,
            Integer requesterId,
            String reason,
            String status,
            String rejectionReason,
            OffsetDateTime createdAt,
            OffsetDateTime updatedAt) {}

    public static ResourceRequestView view(ResourceRequest value) {
        return new ResourceRequestView(
                value.getRequestId(),
                value.getDistrictId(),
                value.getRequesterId(),
                value.getReason(),
                value.getStatus(),
                value.getRejectionReason(),
                value.getCreatedAt(),
                value.getUpdatedAt());
    }

    public record RequestItemView(Integer requestId, Integer resourceTypeId, BigDecimal quantity) {}

    public static RequestItemView view(RequestItem value) {
        return new RequestItemView(
                value.getRequestId(), value.getResourceTypeId(), value.getQuantity());
    }

    public record CourierTripView(
            Integer tripId,
            String kind,
            String pickupPoint,
            Integer courierId,
            Integer coordinatorId,
            Integer requestId,
            Integer toWarehouseId,
            String status,
            String result,
            OffsetDateTime createdAt,
            OffsetDateTime updatedAt) {}

    public static CourierTripView view(CourierTrip value) {
        return new CourierTripView(
                value.getTripId(),
                value.getKind(),
                value.getPickupPoint(),
                value.getCourierId(),
                value.getCoordinatorId(),
                value.getRequestId(),
                value.getToWarehouseId(),
                value.getStatus(),
                value.getResult(),
                value.getCreatedAt(),
                value.getUpdatedAt());
    }

    public record TripItemView(
            Integer tripId,
            Integer resourceTypeId,
            BigDecimal plannedQuantity,
            BigDecimal actualQuantity,
            OffsetDateTime updatedAt) {}

    public static TripItemView view(TripItem value) {
        return new TripItemView(
                value.getTripId(),
                value.getResourceTypeId(),
                value.getPlannedQuantity(),
                value.getActualQuantity(),
                value.getUpdatedAt());
    }

    public record MeatBatchView(
            Integer batchId,
            Integer tripId,
            Integer resourceTypeId,
            String batchNumber,
            BigDecimal quantity,
            Integer inspectedBy,
            String inspectionStatus,
            String conclusion,
            OffsetDateTime updatedAt) {}

    public static MeatBatchView view(MeatBatch value) {
        return new MeatBatchView(
                value.getBatchId(),
                value.getTripId(),
                value.getResourceTypeId(),
                value.getBatchNumber(),
                value.getQuantity(),
                value.getInspectedBy(),
                value.getInspectionStatus(),
                value.getConclusion(),
                value.getUpdatedAt());
    }

    public record StockMovementView(
            Integer movementId,
            Integer warehouseId,
            Integer tripId,
            Integer resourceTypeId,
            String operation,
            BigDecimal quantity,
            Integer authorId,
            OffsetDateTime createdAt) {}

    public static StockMovementView view(StockMovement value) {
        return new StockMovementView(
                value.getMovementId(),
                value.getWarehouseId(),
                value.getTripId(),
                value.getResourceTypeId(),
                value.getOperation(),
                value.getQuantity(),
                value.getAuthorId(),
                value.getCreatedAt());
    }

    public record MedicalVisitView(
            Integer visitId,
            Integer patientId,
            Integer doctorId,
            OffsetDateTime scheduledAt,
            String status,
            String symptoms,
            String healthState,
            String prescription,
            OffsetDateTime examinedAt,
            OffsetDateTime updatedAt) {}

    public static MedicalVisitView view(MedicalVisit value) {
        return new MedicalVisitView(
                value.getVisitId(),
                value.getPatientId(),
                value.getDoctorId(),
                value.getScheduledAt(),
                value.getStatus(),
                value.getSymptoms(),
                value.getHealthState(),
                value.getPrescription(),
                value.getExaminedAt(),
                value.getUpdatedAt());
    }

    public record NotificationView(
            Integer notificationId,
            Integer userId,
            Integer versionId,
            Integer visitId,
            String message,
            OffsetDateTime createdAt,
            OffsetDateTime readAt) {}

    public static NotificationView view(Notification value) {
        return new NotificationView(
                value.getNotificationId(),
                value.getUserId(),
                value.getVersionId(),
                value.getVisitId(),
                value.getMessage(),
                value.getCreatedAt(),
                value.getReadAt());
    }

    public record ExpeditionView(
            Integer expeditionId,
            Integer districtId,
            Integer coordinatorId,
            Integer responsibleId,
            String goal,
            String status,
            String report,
            OffsetDateTime updatedAt) {}

    public static ExpeditionView view(Expedition value) {
        return new ExpeditionView(
                value.getExpeditionId(),
                value.getDistrictId(),
                value.getCoordinatorId(),
                value.getResponsibleId(),
                value.getGoal(),
                value.getStatus(),
                value.getReport(),
                value.getUpdatedAt());
    }

    public record SampleView(Integer sampleId, Integer expeditionId, String label) {}

    public static SampleView view(Sample value) {
        return new SampleView(value.getSampleId(), value.getExpeditionId(), value.getLabel());
    }

    public record ExperimentView(
            Integer experimentId,
            Integer sampleId,
            Integer doctorId,
            String goal,
            String result,
            String conclusion,
            OffsetDateTime updatedAt) {}

    public static ExperimentView view(Experiment value) {
        return new ExperimentView(
                value.getExperimentId(),
                value.getSampleId(),
                value.getDoctorId(),
                value.getGoal(),
                value.getResult(),
                value.getConclusion(),
                value.getUpdatedAt());
    }

    public record RelocationView(
            Integer relocationId,
            Integer residentId,
            Integer fromDistrictId,
            Integer toDistrictId,
            Integer coordinatorId,
            String reason,
            String status,
            String resultReason,
            OffsetDateTime updatedAt) {}

    public static RelocationView view(Relocation value) {
        return new RelocationView(
                value.getRelocationId(),
                value.getResidentId(),
                value.getFromDistrictId(),
                value.getToDistrictId(),
                value.getCoordinatorId(),
                value.getReason(),
                value.getStatus(),
                value.getResultReason(),
                value.getUpdatedAt());
    }

    public record AuditLogView(
            Integer logId,
            Integer userId,
            String tableName,
            String operation,
            String recordKey,
            OffsetDateTime createdAt) {}

    public static AuditLogView view(AuditLog value) {
        return new AuditLogView(
                value.getLogId(),
                value.getUserId(),
                value.getTableName(),
                value.getOperation(),
                value.getRecordKey(),
                value.getCreatedAt());
    }

    public record StockView(Integer warehouseId, Integer resourceTypeId, BigDecimal quantity) {}

    public record MapView(
            Integer districtId, String name, boolean quarantine, String restrictions) {}
}
