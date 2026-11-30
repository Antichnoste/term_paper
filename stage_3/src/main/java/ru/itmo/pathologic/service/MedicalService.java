package ru.itmo.pathologic.service;

import ru.itmo.pathologic.entity.*;
import java.util.ArrayList;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.itmo.pathologic.repository.*;
import ru.itmo.pathologic.entity.MedicalVisit;
import ru.itmo.pathologic.dto.*;
import java.time.OffsetDateTime;
import java.util.List;

/** Работа с приемами, результатами осмотра и личными уведомлениями пользователя. */
@Service
@Transactional
@RequiredArgsConstructor
public class MedicalService {
    private final MedicalVisitRepository visits;
    private final ApplicationUserRepository users;
    private final NotificationRepository notifications;
    private final AccessPolicy access;
    private final PersistenceSupport store;

    public Views.MedicalVisitView schedule(Commands.Visit command) {
        access.require("doctor");
        users.findById(command.patientId()).orElseThrow(BusinessException::missing);
        MedicalVisit visit = new MedicalVisit();
        visit.setPatientId(command.patientId());
        visit.setDoctorId(access.userId());
        visit.setScheduledAt(command.scheduledAt());
        visit.setStatus("scheduled");
        return Views.view(store.save(visits, visit));
    }

    /**
     * Изменять можно только свой незавершенный прием; блокировка исключает параллельные изменения.
     */
    private MedicalVisit editable(int id) {
        access.require("doctor");
        MedicalVisit visit = visits.lockById(id).orElseThrow(BusinessException::missing);
        access.owner(visit.getDoctorId());
        AccessPolicy.state(visit.getStatus(), "scheduled");
        return visit;
    }

    public Views.MedicalVisitView reschedule(int id, Commands.Reschedule command) {
        MedicalVisit visit = editable(id);
        visit.setScheduledAt(command.scheduledAt());
        return Views.view(store.save(visits, visit));
    }

    public Views.MedicalVisitView cancel(int id) {
        MedicalVisit visit = editable(id);
        visit.setStatus("cancelled");
        return Views.view(store.save(visits, visit));
    }

    /**
     * Триггер сохранит уведомление пациенту и аудит в той же транзакции, что и результат осмотра.
     */
    public Views.MedicalVisitView examine(int id, Commands.Examination command) {
        MedicalVisit visit = editable(id);
        visit.setSymptoms(command.symptoms());
        visit.setHealthState(command.healthState());
        visit.setPrescription(command.prescription());
        visit.setStatus("completed");
        visit.setExaminedAt(OffsetDateTime.now(java.time.ZoneOffset.UTC));
        return Views.view(store.save(visits, visit));
    }

    @Transactional(readOnly = true)
    public List<Views.MedicalVisitView> myVisits() {
        List<Views.MedicalVisitView> result = new ArrayList<>();
        for (MedicalVisit value : visits.findByPatientIdOrderByScheduledAtDesc(access.userId())) {
            result.add(Views.view(value));
        }
        return result;
    }

    @Transactional(readOnly = true)
    public List<Views.MedicalVisitView> doctorVisits() {
        access.require("doctor");
        List<Views.MedicalVisitView> result = new ArrayList<>();
        for (MedicalVisit value : visits.findByDoctorIdOrderByScheduledAtAsc(access.userId())) {
            result.add(Views.view(value));
        }
        return result;
    }

    /** Медицинские сведения доступны самому пациенту либо назначенному врачу. */
    @Transactional(readOnly = true)
    public Views.MedicalVisitView visit(int id) {
        MedicalVisit visit = visits.findById(id).orElseThrow(BusinessException::missing);
        if (!Integer.valueOf(access.userId()).equals(visit.getPatientId())) {
            access.require("doctor");
            access.owner(visit.getDoctorId());
        }
        return Views.view(visit);
    }

    @Transactional(readOnly = true)
    public List<Views.NotificationView> notifications() {
        List<Views.NotificationView> result = new ArrayList<>();
        for (Notification value : notifications.findByUserIdOrderByCreatedAtDesc(access.userId())) {
            result.add(Views.view(value));
        }
        return result;
    }

    /** Прочтение отмечает только владелец; повторный запрос сохраняет первоначальное время. */
    public Views.NotificationView readNotification(int id) {
        Notification value = notifications.lockById(id).orElseThrow(BusinessException::missing);
        access.owner(value.getUserId());
        if (value.getReadAt() == null)
            value.setReadAt(OffsetDateTime.now(java.time.ZoneOffset.UTC));
        return Views.view(store.save(notifications, value));
    }
}
