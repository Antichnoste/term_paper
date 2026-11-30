package ru.itmo.pathologic.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.itmo.pathologic.repository.*;
import ru.itmo.pathologic.entity.MedicalVisit;
import ru.itmo.pathologic.dto.*;
import java.time.OffsetDateTime;
import java.util.List;

@Service
@Transactional
public class MedicalService {
    private final MedicalVisitRepository visits;
    private final ApplicationUserRepository users;
    private final NotificationRepository notifications;
    private final AccessPolicy access;
    private final PersistenceSupport store;
    public MedicalService(MedicalVisitRepository visits,ApplicationUserRepository users,NotificationRepository notifications,AccessPolicy access,PersistenceSupport store) {
        this.visits=visits;this.users=users;this.notifications=notifications;this.access=access;this.store=store;
    }
    public Views.MedicalVisitView schedule(Commands.Visit command) {
        access.require("doctor");users.findById(command.patientId()).orElseThrow(BusinessException::missing);
        var visit=new MedicalVisit();visit.setPatientId(command.patientId());visit.setDoctorId(access.userId());visit.setScheduledAt(command.scheduledAt());visit.setStatus("scheduled");
        return Views.view(store.save(visits,visit));
    }
    private MedicalVisit editable(int id) {
        access.require("doctor");var visit=visits.lockById(id).orElseThrow(BusinessException::missing);access.owner(visit.getDoctorId());AccessPolicy.state(visit.getStatus(),"scheduled");return visit;
    }
    public Views.MedicalVisitView reschedule(int id,Commands.Reschedule command) {
        var visit=editable(id);visit.setScheduledAt(command.scheduledAt());return Views.view(store.save(visits,visit));
    }
    public Views.MedicalVisitView cancel(int id) {
        var visit=editable(id);visit.setStatus("cancelled");return Views.view(store.save(visits,visit));
    }
    public Views.MedicalVisitView examine(int id,Commands.Examination command) {
        var visit=editable(id);visit.setSymptoms(command.symptoms());visit.setHealthState(command.healthState());visit.setPrescription(command.prescription());
        visit.setStatus("completed");visit.setExaminedAt(OffsetDateTime.now(java.time.ZoneOffset.UTC));return Views.view(store.save(visits,visit));
    }
    @Transactional(readOnly=true)
    public List<Views.MedicalVisitView> myVisits() { return visits.findByPatientIdOrderByScheduledAtDesc(access.userId()).stream().map(Views::view).toList(); }
    @Transactional(readOnly=true)
    public List<Views.MedicalVisitView> doctorVisits() { access.require("doctor");return visits.findByDoctorIdOrderByScheduledAtAsc(access.userId()).stream().map(Views::view).toList(); }
    @Transactional(readOnly=true)
    public Views.MedicalVisitView visit(int id) {
        var visit=visits.findById(id).orElseThrow(BusinessException::missing);
        if(!Integer.valueOf(access.userId()).equals(visit.getPatientId())) { access.require("doctor");access.owner(visit.getDoctorId()); }
        return Views.view(visit);
    }
    @Transactional(readOnly=true)
    public List<Views.NotificationView> notifications() { return notifications.findByUserIdOrderByCreatedAtDesc(access.userId()).stream().map(Views::view).toList(); }
    public Views.NotificationView readNotification(int id) {
        var value=notifications.lockById(id).orElseThrow(BusinessException::missing);access.owner(value.getUserId());
        if(value.getReadAt()==null)value.setReadAt(OffsetDateTime.now(java.time.ZoneOffset.UTC));return Views.view(store.save(notifications,value));
    }
}
