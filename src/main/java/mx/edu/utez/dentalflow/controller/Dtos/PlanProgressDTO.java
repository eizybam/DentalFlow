package mx.edu.utez.dentalflow.controller.Dtos;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import mx.edu.utez.dentalflow.model.planstage.PlanStage;
import mx.edu.utez.dentalflow.model.treatmentplan.TreatmentPlan;

import java.util.List;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class PlanProgressDTO {
    private TreatmentPlan plan;
    private PlanStage currentStage;
    private int totalStages;
    private long documentedStages;
    private List<PlanStage> stages;
}
