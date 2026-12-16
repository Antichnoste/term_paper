package ru.itmo.pathologic.service;

import java.time.OffsetDateTime;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.itmo.pathologic.config.security.AccessPolicy;
import ru.itmo.pathologic.dto.Commands;
import ru.itmo.pathologic.entity.*;
import ru.itmo.pathologic.repository.*;

@Service
@Transactional
@RequiredArgsConstructor
public class MedicalService {
    private final MedicalVisitRepository visits;
    private final ApplicationUserRepository users;
    private final NotificationRepository notifications;
    private final AuditLogRepository auditLog;
    private final AccessPolicy access;

    public MedicalVisit schedule(Commands.Visit command) {
        access.requireAssignee("doctor");
        users.findById(command.patientId()).orElseThrow(BusinessException::missing);
        MedicalVisit visit = new MedicalVisit();
        visit.setPatientId(command.patientId());
        visit.setDoctorId(access.userId());
        visit.setScheduledAt(command.scheduledAt());
        visit.setStatus("scheduled");
        return visits.saveAndFlush(visit);
    }

    private MedicalVisit editable(int id) {
        access.require("doctor");
        MedicalVisit visit = visits.lockById(id).orElseThrow(BusinessException::missing);
        access.owner(visit.getDoctorId());
        BusinessException.requireState(visit.getStatus(), "scheduled");
        return visit;
    }

    public MedicalVisit reschedule(int id, Commands.Reschedule command) {
        MedicalVisit visit = editable(id);
        visit.setScheduledAt(command.scheduledAt());
        return visits.saveAndFlush(visit);
    }

    public MedicalVisit cancel(int id) {
        MedicalVisit visit = editable(id);
        visit.setStatus("cancelled");
        return visits.saveAndFlush(visit);
    }

    public MedicalVisit examine(int id, Commands.Examination command) {
        MedicalVisit visit = editable(id);
        visit.setSymptoms(command.symptoms());
        visit.setHealthState(command.healthState());
        visit.setPrescription(command.prescription());
        visit.setStatus("completed");
        visit.setExaminedAt(OffsetDateTime.now(java.time.ZoneOffset.UTC));
        return visits.saveAndFlush(visit);
    }

    @Transactional(readOnly = true)
    public List<MedicalVisit> myVisits() {
        return visits.findByPatientIdOrderByScheduledAtDesc(access.userId());
    }

    @Transactional(readOnly = true)
    public List<MedicalVisit> doctorVisits() {
        access.require("doctor");
        return visits.findByDoctorIdOrderByScheduledAtAsc(access.userId());
    }

    @Transactional(readOnly = true)
    public MedicalVisit visit(int id) {
        MedicalVisit visit = visits.findById(id).orElseThrow(BusinessException::missing);
        if (!Integer.valueOf(access.userId()).equals(visit.getPatientId())) {
            access.require("doctor");
            access.owner(visit.getDoctorId());
        }
        return visit;
    }

    @Transactional(readOnly = true)
    public List<Notification> notifications() {
        return notifications.findByUserIdOrderByCreatedAtDesc(access.userId());
    }

    public Notification readNotification(int id) {
        Notification value = notifications.lockById(id).orElseThrow(BusinessException::missing);
        access.owner(value.getUserId());
        if (value.getReadAt() == null) {
            value.setReadAt(OffsetDateTime.now(java.time.ZoneOffset.UTC));
            auditLog.add(access.userId(), "notification", "READ", id);
        }
        return notifications.saveAndFlush(value);
    }
}
