package mx.edu.utez.dentalflow.service;

import mx.edu.utez.dentalflow.controller.Dtos.OpenPlanDTO;
import mx.edu.utez.dentalflow.exception.InvalidStateException;
import mx.edu.utez.dentalflow.exception.ResourceNotFoundException;
import mx.edu.utez.dentalflow.model.incompatibilityrule.ItemType;
import mx.edu.utez.dentalflow.model.patient.Patient;
import mx.edu.utez.dentalflow.model.planstage.PlanStage;
import mx.edu.utez.dentalflow.model.planstage.StageStatus;
import mx.edu.utez.dentalflow.model.plantemplate.PlanTemplate;
import mx.edu.utez.dentalflow.model.templatestage.TemplateStage;
import mx.edu.utez.dentalflow.model.tooth.Tooth;
import mx.edu.utez.dentalflow.model.treatmentplan.PlanStatus;
import mx.edu.utez.dentalflow.model.treatmentplan.TreatmentPlan;
import mx.edu.utez.dentalflow.repository.PlanStageRepository;
import mx.edu.utez.dentalflow.repository.TemplateStageRepository;
import mx.edu.utez.dentalflow.repository.TreatmentPlanRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class TreatmentPlanService {
    @Autowired
    private TreatmentPlanRepository treatmentPlanRepository;

    @Autowired
    private PlanStageRepository planStageRepository;

    @Autowired
    private TemplateStageRepository templateStageRepository;

    @Autowired
    private PlanTemplateService planTemplateService;

    @Autowired
    private PatientService patientService;

    @Autowired
    private ToothService toothService;

    @Autowired
    private IncompatibilityRuleService incompatibilityRuleService;

    public List<TreatmentPlan> getAll(){
        return treatmentPlanRepository.findAll();
    }

    public TreatmentPlan findById(Long id){
        return treatmentPlanRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Treatment plan with ID " + id + " does not exist."));
    }

    public List<TreatmentPlan> getByPatient(Long patientId){
        patientService.findById(patientId);
        return treatmentPlanRepository.findByPatientId(patientId);
    }

    public List<TreatmentPlan> getByPatientAndTooth(Long patientId, Integer toothId){
        patientService.findById(patientId);
        toothService.findById(toothId);
        return treatmentPlanRepository.findByPatientIdAndToothId(patientId, toothId);
    }

    public List<PlanStage> getStages(Long planId){
        findById(planId);
        return planStageRepository.findByPlanIdOrderByStageOrder(planId);
    }

    public PlanStage findStageById(Long stageId){
        return planStageRepository.findById(stageId)
                .orElseThrow(() -> new ResourceNotFoundException("Plan stage with ID " + stageId + " does not exist."));
    }

    public PlanStage getCurrentStage(Long planId){
        TreatmentPlan plan = findById(planId);
        if (plan.getStatus() != PlanStatus.IN_PROGRESS) {
            throw new InvalidStateException("Treatment plan with ID " + planId + " is " + plan.getStatus() + " and has no current stage.");
        }
        return planStageRepository.findFirstByPlanIdAndStatus(planId, StageStatus.CURRENT)
                .orElseThrow(() -> new InvalidStateException("Treatment plan with ID " + planId + " has no current stage."));
    }

    /**
     * Opens a plan from a template over one tooth of the patient.
     * The template stages are copied: the first one becomes CURRENT and the rest stay PENDING.
     */
    @Transactional
    public TreatmentPlan openPlan(OpenPlanDTO planDTO){
        PlanTemplate template = planTemplateService.findActiveById(planDTO.getTemplateId());
        Patient patient = patientService.findById(planDTO.getPatientId());
        Tooth tooth = toothService.findById(planDTO.getToothId());

        List<TemplateStage> templateStages = templateStageRepository.findByTemplateIdOrderByStageOrder(template.getId());
        if (templateStages.isEmpty()) {
            throw new InvalidStateException("Plan template with ID " + template.getId() + " has no stages.");
        }

        if (treatmentPlanRepository.existsByPatientIdAndToothIdAndStatus(patient.getId(), tooth.getId(), PlanStatus.IN_PROGRESS)) {
            throw new InvalidStateException("Tooth " + tooth.getFdiNumber() + " of patient with ID " + patient.getId() + " already has a plan in progress.");
        }

        incompatibilityRuleService.validateCompatibility(ItemType.PLAN, template.getId(), patient.getId(), tooth.getId());

        TreatmentPlan plan = new TreatmentPlan();
        plan.setTemplate(template);
        plan.setPatient(patient);
        plan.setTooth(tooth);
        plan.setStatus(PlanStatus.IN_PROGRESS);
        plan.setOpenedAt(LocalDateTime.now());
        TreatmentPlan saved = treatmentPlanRepository.save(plan);

        boolean first = true;
        for (TemplateStage templateStage : templateStages) {
            PlanStage stage = new PlanStage();
            stage.setPlan(saved);
            stage.setTemplateStage(templateStage);
            stage.setStageOrder(templateStage.getStageOrder());
            stage.setName(templateStage.getName());
            stage.setEstimatedMinutes(templateStage.getEstimatedMinutes());
            stage.setPrice(templateStage.getPrice());
            stage.setStatus(first ? StageStatus.CURRENT : StageStatus.PENDING);
            planStageRepository.save(stage);
            first = false;
        }
        return saved;
    }
}
