package ru.itmo.pathologic.service;

import java.util.HashSet;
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
public class ResearchService {
    private final ExpeditionRepository expeditions;
    private final SampleRepository samples;
    private final ExperimentRepository experiments;
    private final DistrictRepository districts;
    private final ApplicationUserRepository users;
    private final CriticalOperations operations;
    private final AccessPolicy access;
    private final AuditLogRepository auditLog;

    public Expedition create(Commands.Expedition command) {
        access.require("coordinator");
        districts.findById(command.districtId()).orElseThrow(BusinessException::missing);
        users.findById(command.responsibleId()).orElseThrow(BusinessException::missing);
        Expedition value = new Expedition();
        value.setDistrictId(command.districtId());
        value.setCoordinatorId(access.userId());
        value.setResponsibleId(command.responsibleId());
        value.setGoal(command.goal());
        value.setStatus("planned");
        value = expeditions.saveAndFlush(value);
        auditLog.add(access.userId(), "expedition", "INSERT", value.getExpeditionId());
        return value;
    }

    public Expedition transition(int id, String next) {
        access.require("coordinator");
        Expedition value = expeditions.lockById(id).orElseThrow(BusinessException::missing);
        access.owner(value.getCoordinatorId());
        BusinessException.requireState(value.getStatus(), "planned");
        value.setStatus(next);
        value = expeditions.saveAndFlush(value);
        auditLog.add(access.userId(), "expedition", next, id);
        return value;
    }

    public Expedition finish(int id, Commands.ExpeditionResult command) {
        access.require("coordinator");
        Expedition value = expeditions.lockById(id).orElseThrow(BusinessException::missing);
        access.owner(value.getCoordinatorId());
        BusinessException.requireState(value.getStatus(), "in_progress");
        if (new HashSet<>(command.labels()).size() != command.labels().size())
            throw BusinessException.invalid("Метки образцов не должны повторяться");
        operations.finishExpedition(id, command.report(), command.labels());
        return expeditions.findById(id).orElseThrow(BusinessException::missing);
    }

    public Experiment experiment(Commands.Experiment command) {
        access.require("doctor");
        Sample sample = samples.lockById(command.sampleId()).orElseThrow(BusinessException::missing);
        Expedition expedition =
                expeditions
                        .findById(sample.getExpeditionId())
                        .orElseThrow(BusinessException::missing);
        BusinessException.requireState(expedition.getStatus(), "completed");
        Experiment value = new Experiment();
        value.setSampleId(command.sampleId());
        value.setDoctorId(access.userId());
        value.setGoal(command.goal());
        value = experiments.saveAndFlush(value);
        auditLog.add(access.userId(), "experiment", "INSERT", value.getExperimentId());
        return value;
    }

    public Experiment finishExperiment(int id, Commands.ExperimentResult command) {
        access.require("doctor");
        Experiment value = experiments.lockById(id).orElseThrow(BusinessException::missing);
        access.owner(value.getDoctorId());
        if (value.getResult() != null) throw BusinessException.conflict("Эксперимент уже завершен");
        value.setResult(command.result());
        value.setConclusion(command.conclusion());
        value = experiments.saveAndFlush(value);
        auditLog.add(access.userId(), "experiment", "FINISH", id);
        return value;
    }

    @Transactional(readOnly = true)
    public List<Expedition> expeditions() {
        access.require("coordinator", "doctor");
        return expeditions.findAll(Sort.by("expeditionId"));
    }

    @Transactional(readOnly = true)
    public List<Sample> samples(int expedition) {
        access.require("coordinator", "doctor");
        return samples.findByExpeditionId(expedition);
    }

    @Transactional(readOnly = true)
    public List<Experiment> experiments() {
        access.require("doctor");
        return experiments.findAll(Sort.by("experimentId"));
    }
}
