package mx.edu.utez.dentalflow.service;

import mx.edu.utez.dentalflow.controller.Dtos.PlanTemplateDTO;
import mx.edu.utez.dentalflow.controller.Dtos.TemplateStageDTO;
import mx.edu.utez.dentalflow.exception.BadRequestException;
import mx.edu.utez.dentalflow.exception.DuplicateResourceException;
import mx.edu.utez.dentalflow.exception.InactiveResourceException;
import mx.edu.utez.dentalflow.exception.InvalidStateException;
import mx.edu.utez.dentalflow.exception.ResourceNotFoundException;
import mx.edu.utez.dentalflow.model.plantemplate.PlanTemplate;
import mx.edu.utez.dentalflow.model.templatestage.TemplateStage;
import mx.edu.utez.dentalflow.repository.PlanTemplateRepository;
import mx.edu.utez.dentalflow.repository.TemplateStageRepository;
import mx.edu.utez.dentalflow.repository.TreatmentPlanRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;

@Service
public class PlanTemplateService {
    @Autowired
    private PlanTemplateRepository planTemplateRepository;

    @Autowired
    private TemplateStageRepository templateStageRepository;

    @Autowired
    private TreatmentPlanRepository treatmentPlanRepository;

    public List<PlanTemplate> getAll(){
        return planTemplateRepository.findAll();
    }

    public List<PlanTemplate> getActive(){
        return planTemplateRepository.findByActiveTrue();
    }

    public PlanTemplate findById(Integer id){
        return planTemplateRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Plan template with ID " + id + " does not exist."));
    }

    public PlanTemplate findActiveById(Integer id){
        PlanTemplate template = findById(id);
        if (!template.isActive()) {
            throw new InactiveResourceException("Plan template with ID " + id + " is not active.");
        }
        return template;
    }

    public List<TemplateStage> getStages(Integer templateId){
        findById(templateId);
        return templateStageRepository.findByTemplateIdOrderByStageOrder(templateId);
    }

    @Transactional
    public PlanTemplate createTemplate(PlanTemplateDTO templateDTO){
        String name = templateDTO.getName().trim();
        if (planTemplateRepository.existsByName(name)) {
            throw new DuplicateResourceException("A plan template with name " + name + " already exists.");
        }
        validateStages(templateDTO.getStages());

        PlanTemplate template = new PlanTemplate();
        template.setName(name);
        template.setDescription(templateDTO.getDescription());
        template.setActive(templateDTO.getActive() == null || templateDTO.getActive());
        PlanTemplate saved = planTemplateRepository.save(template);

        saveStages(saved, templateDTO.getStages());
        return saved;
    }

    @Transactional
    public PlanTemplate updateTemplate(Integer id, PlanTemplateDTO templateDTO){
        PlanTemplate template = findById(id);
        String name = templateDTO.getName().trim();
        if (planTemplateRepository.existsByNameAndIdNot(name, id)) {
            throw new DuplicateResourceException("A plan template with name " + name + " already exists.");
        }

        template.setName(name);
        template.setDescription(templateDTO.getDescription());
        if (templateDTO.getActive() != null) {
            template.setActive(templateDTO.getActive());
        }
        return planTemplateRepository.save(template);
    }

    @Transactional
    public PlanTemplate changeStatus(Integer id, boolean active){
        PlanTemplate template = findById(id);
        template.setActive(active);
        return planTemplateRepository.save(template);
    }

    /**
     * Stages can only be replaced while no plan has been opened from the template,
     * so the stages already copied into open plans are never rearranged.
     */
    @Transactional
    public List<TemplateStage> replaceStages(Integer templateId, List<TemplateStageDTO> stages){
        PlanTemplate template = findById(templateId);
        if (treatmentPlanRepository.existsByTemplateId(templateId)) {
            throw new InvalidStateException("Plan template with ID " + templateId + " already has plans opened, create a new template instead.");
        }
        validateStages(stages);

        templateStageRepository.deleteAll(templateStageRepository.findByTemplateIdOrderByStageOrder(templateId));
        templateStageRepository.flush();
        return saveStages(template, stages);
    }

    private void validateStages(List<TemplateStageDTO> stages){
        if (stages == null || stages.isEmpty()) {
            throw new BadRequestException("A plan template needs at least one stage.");
        }
        List<Byte> orders = stages.stream()
                .map(TemplateStageDTO::getStageOrder)
                .sorted()
                .toList();
        for (int i = 0; i < orders.size(); i++) {
            if (orders.get(i) != i + 1) {
                throw new BadRequestException("Stage orders must be consecutive starting at 1 without repeating.");
            }
        }
    }

    private List<TemplateStage> saveStages(PlanTemplate template, List<TemplateStageDTO> stages){
        List<TemplateStage> entities = stages.stream()
                .sorted(Comparator.comparing(TemplateStageDTO::getStageOrder))
                .map(stageDTO -> {
                    TemplateStage stage = new TemplateStage();
                    stage.setTemplate(template);
                    stage.setStageOrder(stageDTO.getStageOrder());
                    stage.setName(stageDTO.getName().trim());
                    stage.setEstimatedMinutes(stageDTO.getEstimatedMinutes());
                    stage.setPrice(stageDTO.getPrice());
                    return stage;
                })
                .toList();
        return templateStageRepository.saveAll(entities);
    }
}
