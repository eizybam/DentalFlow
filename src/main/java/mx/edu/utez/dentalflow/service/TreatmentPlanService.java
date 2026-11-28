package mx.edu.utez.dentalflow.service;

import mx.edu.utez.dentalflow.controller.Dtos.CancelPlanDTO;
import mx.edu.utez.dentalflow.controller.Dtos.OpenPlanDTO;
import mx.edu.utez.dentalflow.controller.Dtos.PlanProgressDTO;
import mx.edu.utez.dentalflow.exception.InvalidStateException;
import mx.edu.utez.dentalflow.exception.ResourceNotFoundException;
import mx.edu.utez.dentalflow.model.appointment.Appointment;
import mx.edu.utez.dentalflow.model.appointment.AppointmentStatus;
import mx.edu.utez.dentalflow.model.incompatibilityrule.ItemType;
import mx.edu.utez.dentalflow.model.patient.Patient;
import mx.edu.utez.dentalflow.model.planstage.PlanStage;
import mx.edu.utez.dentalflow.model.planstage.StageStatus;
import mx.edu.utez.dentalflow.model.plantemplate.PlanTemplate;
import mx.edu.utez.dentalflow.model.templatestage.TemplateStage;
import mx.edu.utez.dentalflow.model.tooth.Tooth;
import mx.edu.utez.dentalflow.model.treatmentplan.PlanStatus;
import mx.edu.utez.dentalflow.model.treatmentplan.TreatmentPlan;
import mx.edu.utez.dentalflow.repository.AppointmentRepository;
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
    private AppointmentRepository appointmentRepository;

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

    /**
     * Cancels a plan in progress. Documented stages, notes and charges are kept;
     * pending stages are cancelled and their scheduled appointments too.
     */
    @Transactional
    public TreatmentPlan cancelPlan(Long id, CancelPlanDTO cancelDTO){
        TreatmentPlan plan = findById(id);
        if (plan.getStatus() != PlanStatus.IN_PROGRESS) {
            throw new InvalidStateException("Treatment plan with ID " + id + " can not be cancelled because its status is " + plan.getStatus() + ".");
        }
        if (appointmentRepository.existsByPlanStagePlanIdAndStatus(id, AppointmentStatus.IN_CARE)) {
            throw new InvalidStateException("Treatment plan with ID " + id + " has an appointment in care, finish it before cancelling the plan.");
        }

        List<PlanStage> stages = planStageRepository.findByPlanIdOrderByStageOrder(id);
        for (PlanStage stage : stages) {
            if (stage.getStatus() == StageStatus.PENDING || stage.getStatus() == StageStatus.CURRENT) {
                stage.setStatus(StageStatus.CANCELLED);
            }
        }
        planStageRepository.saveAll(stages);

        List<Appointment> scheduled = appointmentRepository.findByPlanStagePlanIdAndStatus(id, AppointmentStatus.SCHEDULED);
        scheduled.forEach(appointment -> appointment.setStatus(AppointmentStatus.CANCELLED));
        appointmentRepository.saveAll(scheduled);

        plan.setStatus(PlanStatus.CANCELLED);
        plan.setCancelledAt(LocalDateTime.now());
        plan.setCancelReason(cancelDTO == null ? null : cancelDTO.getReason());
        return treatmentPlanRepository.save(plan);
    }

    public PlanProgressDTO getProgress(Long planId){
        TreatmentPlan plan = findById(planId);
        List<PlanStage> stages = planStageRepository.findByPlanIdOrderByStageOrder(planId);
        PlanStage current = stages.stream()
                .filter(stage -> stage.getStatus() == StageStatus.CURRENT)
                .findFirst()
                .orElse(null);
        long documented = stages.stream()
                .filter(stage -> stage.getStatus() == StageStatus.DOCUMENTED)
                .count();
        return new PlanProgressDTO(plan, current, stages.size(), documented, stages);
    }

    /**
     * Plan in progress of one tooth of the patient: which stage goes now and which are missing.
     */
    public PlanProgressDTO getCurrentPlanByTooth(Long patientId, Integer toothId){
        patientService.findById(patientId);
        Tooth tooth = toothService.findById(toothId);
        TreatmentPlan plan = treatmentPlanRepository.findFirstByPatientIdAndToothIdAndStatus(patientId, toothId, PlanStatus.IN_PROGRESS)
                .orElseThrow(() -> new ResourceNotFoundException("Tooth " + tooth.getFdiNumber() + " of patient with ID " + patientId + " has no plan in progress."));
        return getProgress(plan.getId());
    }
}
