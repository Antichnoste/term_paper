package ru.itmo.pathologic.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;

public final class Commands {
    private Commands() {}

    public record Login(
            @NotBlank @Size(max = 64) @Schema(example = "coordinator") String login,
            @NotBlank @Size(max = 72) @Schema(format = "password") String password,
            boolean rememberMe) {}

    public record Register(
            @NotBlank @Size(max = 64) @Pattern(regexp = "[A-Za-z0-9_.-]+") String login,
            @NotBlank @Size(max = 200) String name,
            @NotBlank @Size(min = 10, max = 72) String password,
            @NotNull @Positive Integer districtId) {}

    public record Role(@NotNull @Pattern(regexp = "resident|coordinator|doctor|storekeeper|courier") String role) {}

    public record Assessment(
            @NotNull @Positive Integer districtId,
            @NotNull @Pattern(regexp = "safe|infected|recovering") String state,
            @NotNull @Pattern(regexp = "quarantine|clear") String recommendation,
            @NotBlank String reason) {}

    public record Quarantine(
            @NotNull @Positive Integer districtId,
            @NotNull @Positive Integer assessmentId,
            @NotNull @Pattern(regexp = "create|change|close") String action,
            @NotBlank String restrictions,
            @NotBlank String reason) {}

    public record Amount(
            @NotNull @Positive Integer resourceTypeId,
            @NotNull @DecimalMin("0.001") @Digits(integer = 9, fraction = 3) BigDecimal quantity) {}

    public record Actual(
            @NotNull @Positive Integer resourceTypeId,
            @NotNull @DecimalMin("0") @Digits(integer = 9, fraction = 3) BigDecimal quantity) {}

    public record Request(
            @NotNull @Positive Integer districtId,
            @NotBlank String reason,
            @NotEmpty List<@NotNull @Valid Amount> items) {}

    public record Reason(@NotBlank String reason) {}

    public record Trip(
            @NotNull @Pattern(regexp = "station|abattoir|district") String kind,
            @NotBlank String pickupPoint,
            @NotNull @Positive Integer courierId,
            @Positive Integer requestId,
            @Positive Integer toWarehouseId,
            @NotEmpty List<@NotNull @Valid Amount> items) {}

    public record Cargo(@NotEmpty List<@NotNull @Valid Amount> items) {}

    public record FinishTrip(@NotBlank String confirmation, @NotNull List<@NotNull @Valid Actual> items) {}

    public record Batch(
            @NotNull @Positive Integer tripId,
            @NotNull @Positive Integer resourceTypeId,
            @NotBlank String batchNumber,
            @NotNull @DecimalMin("0.001") @Digits(integer = 9, fraction = 3) BigDecimal quantity) {}

    public record Inspection(
            @NotNull @Pattern(regexp = "approved|rejected") String inspectionStatus,
            @NotBlank String conclusion) {}

    public record Visit(
            @NotNull @Positive Integer patientId, @NotNull @Future OffsetDateTime scheduledAt) {}

    public record Reschedule(@NotNull @Future OffsetDateTime scheduledAt) {}

    public record Examination(
            @NotNull String symptoms,
            @NotNull @Pattern(regexp = "healthy|suspected|ill") String healthState,
            @NotBlank String prescription) {}

    public record ExpeditionRequest(@NotNull @Positive Integer districtId, @NotBlank String goal) {}

    public record Assignment(@NotNull @Positive Integer responsibleId) {}

    public record Expedition(
            @NotNull @Positive Integer districtId,
            @NotNull @Positive Integer responsibleId,
            @NotBlank String goal) {}

    public record ExpeditionResult(
            @NotBlank String report, @NotNull List<@NotBlank String> labels) {}

    public record Experiment(@NotNull @Positive Integer sampleId, @NotBlank String goal) {}

    public record ExperimentResult(
            @NotNull @Pattern(regexp = "positive|negative|uncertain") String result,
            @NotBlank String conclusion) {}

    public record Permission(@NotNull Boolean allowed, String reason, @Positive Integer districtId) {}

    public record Relocation(
            @NotNull @Positive Integer residentId,
            @NotNull @Positive Integer toDistrictId,
            @NotBlank String reason) {}
}
