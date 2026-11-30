package ru.itmo.pathologic.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.data.domain.Sort;
import ru.itmo.pathologic.repository.*;
import ru.itmo.pathologic.entity.*;
import ru.itmo.pathologic.dto.*;
import java.util.List;
import java.util.HashSet;

@Service
@Transactional
public class ResearchService {
    private final ExpeditionRepository expeditions;
    private final SampleRepository samples;
    private final ExperimentRepository experiments;
    private final DistrictRepository districts;
    private final ApplicationUserRepository users;
    private final AuditLogRepository logs;
    private final CriticalOperations operations;
    private final AccessPolicy access;
    private final PersistenceSupport store;
    public ResearchService(ExpeditionRepository expeditions,SampleRepository samples,ExperimentRepository experiments,DistrictRepository districts,ApplicationUserRepository users,AuditLogRepository logs,CriticalOperations operations,AccessPolicy access,PersistenceSupport store) {
        this.expeditions=expeditions;this.samples=samples;this.experiments=experiments;this.districts=districts;this.users=users;this.logs=logs;this.operations=operations;this.access=access;this.store=store;
    }
    public Views.ExpeditionView create(Commands.Expedition command) {
        access.require("coordinator");districts.findById(command.districtId()).orElseThrow(BusinessException::missing);users.findById(command.responsibleId()).orElseThrow(BusinessException::missing);
        var value=new Expedition();value.setDistrictId(command.districtId());value.setCoordinatorId(access.userId());value.setResponsibleId(command.responsibleId());value.setGoal(command.goal());value.setStatus("planned");
        value=store.save(expeditions,value);store.audit(logs,access.userId(),"expedition","INSERT",value.getExpeditionId());return Views.view(value);
    }
    public Views.ExpeditionView transition(int id,String next) {
        access.require("coordinator");var value=expeditions.lockById(id).orElseThrow(BusinessException::missing);access.owner(value.getCoordinatorId());AccessPolicy.state(value.getStatus(),"planned");
        value.setStatus(next);value=store.save(expeditions,value);store.audit(logs,access.userId(),"expedition",next,id);return Views.view(value);
    }
    public Views.ExpeditionView finish(int id,Commands.ExpeditionResult command) {
        access.require("coordinator");var value=expeditions.lockById(id).orElseThrow(BusinessException::missing);access.owner(value.getCoordinatorId());AccessPolicy.state(value.getStatus(),"in_progress");
        if(new HashSet<>(command.labels()).size()!=command.labels().size())throw BusinessException.invalid("Метки образцов не должны повторяться");
        operations.finishExpedition(id,command.report(),command.labels());return Views.view(expeditions.findById(id).orElseThrow(BusinessException::missing));
    }
    public Views.ExperimentView experiment(Commands.Experiment command) {
        access.require("doctor");var sample=samples.lockById(command.sampleId()).orElseThrow(BusinessException::missing);
        var expedition=expeditions.findById(sample.getExpeditionId()).orElseThrow(BusinessException::missing);AccessPolicy.state(expedition.getStatus(),"completed");
        var value=new Experiment();value.setSampleId(command.sampleId());value.setDoctorId(access.userId());value.setGoal(command.goal());
        value=store.save(experiments,value);store.audit(logs,access.userId(),"experiment","INSERT",value.getExperimentId());return Views.view(value);
    }
    public Views.ExperimentView finishExperiment(int id,Commands.ExperimentResult command) {
        access.require("doctor");var value=experiments.lockById(id).orElseThrow(BusinessException::missing);access.owner(value.getDoctorId());
        if(value.getResult()!=null)throw BusinessException.conflict("Эксперимент уже завершен");value.setResult(command.result());value.setConclusion(command.conclusion());
        value=store.save(experiments,value);store.audit(logs,access.userId(),"experiment","FINISH",id);return Views.view(value);
    }
    @Transactional(readOnly=true)
    public List<Views.ExpeditionView> expeditions() { access.require("coordinator","doctor");return expeditions.findAll(Sort.by("expeditionId")).stream().map(Views::view).toList(); }
    @Transactional(readOnly=true)
    public List<Views.SampleView> samples(int expedition) { access.require("coordinator","doctor");return samples.findByExpeditionId(expedition).stream().map(Views::view).toList(); }
    @Transactional(readOnly=true)
    public List<Views.ExperimentView> experiments() { access.require("doctor");return experiments.findAll(Sort.by("experimentId")).stream().map(Views::view).toList(); }
}
