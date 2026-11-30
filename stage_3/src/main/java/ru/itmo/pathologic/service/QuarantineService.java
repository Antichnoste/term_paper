package ru.itmo.pathologic.service;

import ru.itmo.pathologic.entity.*;
import java.util.ArrayList;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.data.domain.Sort;
import ru.itmo.pathologic.repository.*;
import ru.itmo.pathologic.entity.Assessment;
import ru.itmo.pathologic.dto.*;
import java.util.List;

/** Оценки врача и версии карантинных приказов. Критическое изменение выполняется функцией БД. */
@Service
@Transactional
@RequiredArgsConstructor
public class QuarantineService {
    private final AssessmentRepository assessments;
    private final QuarantineOrderRepository orders;
    private final OrderVersionRepository versions;
    private final DistrictRepository districts;
    private final AuditLogRepository logs;
    private final CriticalOperations operations;
    private final AccessPolicy access;
    private final PersistenceSupport store;

    public Views.AssessmentView assess(Commands.Assessment command) {
        access.require("doctor");
        districts.findById(command.districtId()).orElseThrow(BusinessException::missing);
        Assessment value = new Assessment();
        value.setDistrictId(command.districtId());
        value.setDoctorId(access.userId());
        value.setState(command.state());
        value.setRecommendation(command.recommendation());
        value.setReason(command.reason());
        value = store.save(assessments, value);
        store.audit(logs, access.userId(), "assessment", "INSERT", value.getAssessmentId());
        return Views.view(value);
    }

    /**
     * SQL-функция проверяет последнюю оценку, создает версию и уведомляет жителей в одной
     * транзакции.
     */
    public Views.OrderVersionView change(Commands.Quarantine command) {
        access.require("coordinator");
        int id =
                operations.changeQuarantine(
                        command.districtId(),
                        command.assessmentId(),
                        command.action(),
                        command.restrictions(),
                        command.reason(),
                        access.userId());
        return Views.view(versions.findById(id).orElseThrow(BusinessException::missing));
    }

    @Transactional(readOnly = true)
    public List<Views.AssessmentView> assessments() {
        access.require("doctor", "coordinator");
        List<Views.AssessmentView> result = new ArrayList<>();
        for (Assessment value : assessments.findAll(Sort.by("assessmentId").descending())) {
            result.add(Views.view(value));
        }
        return result;
    }

    @Transactional(readOnly = true)
    public List<Views.QuarantineOrderView> orders() {
        access.require("doctor", "coordinator");
        List<Views.QuarantineOrderView> result = new ArrayList<>();
        for (QuarantineOrder value : orders.findAll(Sort.by("orderId"))) {
            result.add(Views.view(value));
        }
        return result;
    }

    @Transactional(readOnly = true)
    public List<Views.OrderVersionView> versions(int order) {
        access.require("doctor", "coordinator");
        List<Views.OrderVersionView> result = new ArrayList<>();
        for (OrderVersion value : versions.findByOrderIdOrderByNumberDesc(order)) {
            result.add(Views.view(value));
        }
        return result;
    }
}
