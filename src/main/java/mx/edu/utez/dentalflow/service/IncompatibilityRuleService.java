package mx.edu.utez.dentalflow.service;

import mx.edu.utez.dentalflow.controller.Dtos.IncompatibilityRuleDTO;
import mx.edu.utez.dentalflow.exception.BadRequestException;
import mx.edu.utez.dentalflow.exception.ResourceNotFoundException;
import mx.edu.utez.dentalflow.model.incompatibilityrule.IncompatibilityRule;
import mx.edu.utez.dentalflow.model.incompatibilityrule.ItemType;
import mx.edu.utez.dentalflow.repository.IncompatibilityRuleRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class IncompatibilityRuleService {
    @Autowired
    private IncompatibilityRuleRepository incompatibilityRuleRepository;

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

    private void validateSide(String side, ItemType type, Integer templateId, Integer treatmentId){
        if (type == ItemType.PLAN && (templateId == null || treatmentId != null)) {
            throw new BadRequestException("Item " + side + " is a plan: send only template" + side + "Id.");
        }
        if (type == ItemType.TREATMENT && (treatmentId == null || templateId != null)) {
            throw new BadRequestException("Item " + side + " is a treatment: send only treatment" + side + "Id.");
        }
    }
}
