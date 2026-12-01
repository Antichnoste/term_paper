package ru.itmo.pathologic.service;

import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.itmo.pathologic.config.security.AccessPolicy;
import ru.itmo.pathologic.dto.Commands;
import ru.itmo.pathologic.entity.*;
import ru.itmo.pathologic.repository.*;

@Service
@Transactional
@RequiredArgsConstructor
public class QuarantineService {
    private final AssessmentRepository assessments;
    private final QuarantineOrderRepository orders;
    private final OrderVersionRepository versions;
    private final DistrictRepository districts;
    private final CriticalOperations operations;
    private final AccessPolicy access;
    private final AuditLogRepository auditLog;

    public Assessment assess(Commands.Assessment command) {
        access.require("doctor");
        districts.findById(command.districtId()).orElseThrow(BusinessException::missing);
        Assessment value = new Assessment();
        value.setDistrictId(command.districtId());
        value.setDoctorId(access.userId());
        value.setState(command.state());
        value.setRecommendation(command.recommendation());
        value.setReason(command.reason());
        value = assessments.saveAndFlush(value);
        auditLog.add(access.userId(), "assessment", "INSERT", value.getAssessmentId());
        return value;
    }

    public OrderVersion change(Commands.Quarantine command) {
        access.require("coordinator");
        int id =
                operations.changeQuarantine(
                        command.districtId(),
                        command.assessmentId(),
                        command.action(),
                        command.restrictions(),
                        command.reason(),
                        access.userId());
        return versions.findById(id).orElseThrow(BusinessException::missing);
    }

    @Transactional(readOnly = true)
    public List<Assessment> assessments() {
        access.require("doctor", "coordinator");
        return assessments.findAll(Sort.by("assessmentId").descending());
    }

    @Transactional(readOnly = true)
    public List<QuarantineOrder> orders() {
        access.require("doctor", "coordinator");
        return orders.findAll(Sort.by("orderId"));
    }

    @Transactional(readOnly = true)
    public List<OrderVersion> versions(int order) {
        access.require("doctor", "coordinator");
        return versions.findByOrderIdOrderByNumberDesc(order);
    }
}
