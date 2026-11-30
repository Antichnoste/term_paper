package ru.itmo.pathologic.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.data.domain.Sort;
import ru.itmo.pathologic.repository.*;
import ru.itmo.pathologic.entity.Assessment;
import ru.itmo.pathologic.dto.*;
import java.util.List;

@Service
@Transactional
public class QuarantineService {
    private final AssessmentRepository assessments;
    private final QuarantineOrderRepository orders;
    private final OrderVersionRepository versions;
    private final DistrictRepository districts;
    private final AuditLogRepository logs;
    private final CriticalOperations operations;
    private final AccessPolicy access;
    private final PersistenceSupport store;
    public QuarantineService(AssessmentRepository assessments,QuarantineOrderRepository orders,OrderVersionRepository versions,DistrictRepository districts,AuditLogRepository logs,CriticalOperations operations,AccessPolicy access,PersistenceSupport store) {
        this.assessments=assessments;this.orders=orders;this.versions=versions;this.districts=districts;this.logs=logs;this.operations=operations;this.access=access;this.store=store;
    }
    public Views.AssessmentView assess(Commands.Assessment command) {
        access.require("doctor");districts.findById(command.districtId()).orElseThrow(BusinessException::missing);
        var value=new Assessment();value.setDistrictId(command.districtId());value.setDoctorId(access.userId());
        value.setState(command.state());value.setRecommendation(command.recommendation());value.setReason(command.reason());
        value=store.save(assessments,value);store.audit(logs,access.userId(),"assessment","INSERT",value.getAssessmentId());return Views.view(value);
    }
    public Views.OrderVersionView change(Commands.Quarantine command) {
        access.require("coordinator");
        int id=operations.changeQuarantine(command.districtId(),command.assessmentId(),command.action(),command.restrictions(),command.reason(),access.userId());
        return Views.view(versions.findById(id).orElseThrow(BusinessException::missing));
    }
    @Transactional(readOnly=true)
    public List<Views.AssessmentView> assessments() { access.require("doctor","coordinator");return assessments.findAll(Sort.by("assessmentId").descending()).stream().map(Views::view).toList(); }
    @Transactional(readOnly=true)
    public List<Views.QuarantineOrderView> orders() { access.require("doctor","coordinator");return orders.findAll(Sort.by("orderId")).stream().map(Views::view).toList(); }
    @Transactional(readOnly=true)
    public List<Views.OrderVersionView> versions(int order) { access.require("doctor","coordinator");return versions.findByOrderIdOrderByNumberDesc(order).stream().map(Views::view).toList(); }
}
