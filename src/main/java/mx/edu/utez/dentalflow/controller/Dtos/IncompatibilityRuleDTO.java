package mx.edu.utez.dentalflow.controller.Dtos;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import mx.edu.utez.dentalflow.model.incompatibilityrule.ItemType;
import mx.edu.utez.dentalflow.model.incompatibilityrule.RuleCondition;
import mx.edu.utez.dentalflow.model.incompatibilityrule.RuleScope;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class IncompatibilityRuleDTO {
    @NotNull(message = "Item A type is mandatory.")
    private ItemType itemAType;

    @Positive(message = "Template A ID must be greater than 0.")
    private Integer templateAId;

    @Positive(message = "Treatment A ID must be greater than 0.")
    private Integer treatmentAId;

    @NotNull(message = "Item B type is mandatory.")
    private ItemType itemBType;

    @Positive(message = "Template B ID must be greater than 0.")
    private Integer templateBId;

    @Positive(message = "Treatment B ID must be greater than 0.")
    private Integer treatmentBId;

    @NotNull(message = "Rule condition is mandatory.")
    private RuleCondition ruleCondition;

    @NotNull(message = "Scope is mandatory.")
    private RuleScope scope;

    @Size(max = 255, message = "Description must have at most 255 characters.")
    private String description;
}
