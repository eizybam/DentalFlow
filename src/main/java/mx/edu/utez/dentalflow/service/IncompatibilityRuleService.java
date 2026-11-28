package mx.edu.utez.dentalflow.service;

import mx.edu.utez.dentalflow.controller.Dtos.IncompatibilityRuleDTO;
import mx.edu.utez.dentalflow.exception.BadRequestException;
import mx.edu.utez.dentalflow.exception.IncompatibilityException;
import mx.edu.utez.dentalflow.exception.ResourceNotFoundException;
import mx.edu.utez.dentalflow.model.incompatibilityrule.IncompatibilityRule;
import mx.edu.utez.dentalflow.model.incompatibilityrule.ItemType;
import mx.edu.utez.dentalflow.model.incompatibilityrule.RuleCondition;
import mx.edu.utez.dentalflow.model.incompatibilityrule.RuleScope;
import mx.edu.utez.dentalflow.model.plantemplate.PlanTemplate;
import mx.edu.utez.dentalflow.model.treatment.Treatment;
import mx.edu.utez.dentalflow.model.treatmentplan.PlanStatus;
import mx.edu.utez.dentalflow.repository.AppliedTreatmentRepository;
import mx.edu.utez.dentalflow.repository.IncompatibilityRuleRepository;
import mx.edu.utez.dentalflow.repository.TreatmentPlanRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class IncompatibilityRuleService {
    @Autowired
    private IncompatibilityRuleRepository incompatibilityRuleRepository;

    @Autowired
    private TreatmentPlanRepository treatmentPlanRepository;

    @Autowired
    private AppliedTreatmentRepository appliedTreatmentRepository;

    @Autowired
    private PlanTemplateService planTemplateService;

    @Autowired
    private TreatmentService treatmentService;

    public List<IncompatibilityRule> getAll(){
        return incompatibilityRuleRepository.findAll();
    }

    public IncompatibilityRule findById(Integer id){
        return incompatibilityRuleRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Incompatibility rule with ID " + id + " does not exist."));
    }

    @Transactional
    public IncompatibilityRule createRule(IncompatibilityRuleDTO ruleDTO){
        validateSide("A", ruleDTO.getItemAType(), ruleDTO.getTemplateAId(), ruleDTO.getTreatmentAId());
        validateSide("B", ruleDTO.getItemBType(), ruleDTO.getTemplateBId(), ruleDTO.getTreatmentBId());

        IncompatibilityRule rule = new IncompatibilityRule();
        rule.setItemAType(ruleDTO.getItemAType());
        rule.setItemBType(ruleDTO.getItemBType());
        if (ruleDTO.getItemAType() == ItemType.PLAN) {
            rule.setTemplateA(planTemplateService.findById(ruleDTO.getTemplateAId()));
        } else {
            rule.setTreatmentA(treatmentService.findById(ruleDTO.getTreatmentAId()));
        }
        if (ruleDTO.getItemBType() == ItemType.PLAN) {
            rule.setTemplateB(planTemplateService.findById(ruleDTO.getTemplateBId()));
        } else {
            rule.setTreatmentB(treatmentService.findById(ruleDTO.getTreatmentBId()));
        }
        rule.setRuleCondition(ruleDTO.getRuleCondition());
        rule.setScope(ruleDTO.getScope());
        rule.setDescription(ruleDTO.getDescription());
        return incompatibilityRuleRepository.save(rule);
    }

    @Transactional
    public void deleteRule(Integer id){
        IncompatibilityRule rule = findById(id);
        incompatibilityRuleRepository.delete(rule);
    }

    /**
     * Checks the catalog rules before opening a plan or applying a treatment.
     * Only registered rules can stop the operation: without a rule both items are compatible.
     * The rule condition is evaluated against the other item already registered for the patient
     * (or for the same tooth when the rule scope is SAME_TOOTH):
     * - IN_PROGRESS: the other plan is in progress.
     * - NOT_COMPLETED: the other plan was started but is not completed (in progress or cancelled).
     * - COMPLETED: the other plan is completed or the other treatment was already applied.
     * Applied treatments are always considered completed because they have no stages.
     */
    public void validateCompatibility(ItemType type, Integer itemId, Long patientId, Integer toothId){
        List<IncompatibilityRule> rules = type == ItemType.PLAN
                ? incompatibilityRuleRepository.findByTemplateAIdOrTemplateBId(itemId, itemId)
                : incompatibilityRuleRepository.findByTreatmentAIdOrTreatmentBId(itemId, itemId);

        for (IncompatibilityRule rule : rules) {
            if (rule.getScope() == RuleScope.SAME_TOOTH && toothId == null) {
                continue;
            }
            if (isItem(rule.getItemAType(), rule.getTemplateA(), rule.getTreatmentA(), type, itemId)) {
                checkOther(rule, rule.getItemBType(), rule.getTemplateB(), rule.getTreatmentB(), patientId, toothId);
            }
            if (isItem(rule.getItemBType(), rule.getTemplateB(), rule.getTreatmentB(), type, itemId)) {
                checkOther(rule, rule.getItemAType(), rule.getTemplateA(), rule.getTreatmentA(), patientId, toothId);
            }
        }
    }

    private boolean isItem(ItemType ruleType, PlanTemplate template, Treatment treatment, ItemType type, Integer itemId){
        if (ruleType != type) {
            return false;
        }
        return type == ItemType.PLAN
                ? template != null && template.getId().equals(itemId)
                : treatment != null && treatment.getId().equals(itemId);
    }

    private void checkOther(IncompatibilityRule rule, ItemType otherType, PlanTemplate otherTemplate,
                            Treatment otherTreatment, Long patientId, Integer toothId){
        boolean sameTooth = rule.getScope() == RuleScope.SAME_TOOTH;
        boolean conflict;

        if (otherType == ItemType.PLAN) {
            conflict = treatmentPlanRepository.findByPatientIdAndTemplateId(patientId, otherTemplate.getId())
                    .stream()
                    .filter(plan -> !sameTooth || plan.getTooth().getId().equals(toothId))
                    .anyMatch(plan -> matchesCondition(rule.getRuleCondition(), plan.getStatus()));
        } else {
            conflict = rule.getRuleCondition() == RuleCondition.COMPLETED
                    && appliedTreatmentRepository.findByAppointmentPatientIdAndTreatmentId(patientId, otherTreatment.getId())
                    .stream()
                    .anyMatch(applied -> !sameTooth
                            || (applied.getTooth() != null && applied.getTooth().getId().equals(toothId)));
        }

        if (conflict) {
            String other = otherType == ItemType.PLAN
                    ? "plan " + otherTemplate.getName()
                    : "treatment " + otherTreatment.getName();
            String message = "Operation not allowed by incompatibility rule " + rule.getId()
                    + ": conflicts with " + other + " (" + rule.getRuleCondition() + ", " + rule.getScope() + ").";
            if (rule.getDescription() != null && !rule.getDescription().isBlank()) {
                message += " " + rule.getDescription();
            }
            throw new IncompatibilityException(message);
        }
    }

    private boolean matchesCondition(RuleCondition condition, PlanStatus status){
        return switch (condition) {
            case IN_PROGRESS -> status == PlanStatus.IN_PROGRESS;
            case NOT_COMPLETED -> status != PlanStatus.COMPLETED;
            case COMPLETED -> status == PlanStatus.COMPLETED;
        };
    }

    private void validateSide(String side, ItemType type, Integer templateId, Integer treatmentId){
        if (type == ItemType.PLAN && (templateId == null || treatmentId != null)) {
            throw new BadRequestException("Item " + side + " is a plan: send only template" + side + "Id.");
        }
        if (type == ItemType.TREATMENT && (treatmentId == null || templateId != null)) {
            throw new BadRequestException("Item " + side + " is a treatment: send only treatment" + side + "Id.");
        }
    }
}
