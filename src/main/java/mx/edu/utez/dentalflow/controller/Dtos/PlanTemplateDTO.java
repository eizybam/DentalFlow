package mx.edu.utez.dentalflow.controller.Dtos;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class PlanTemplateDTO {
    @NotBlank(message = "Name is mandatory.")
    @Size(max = 100, message = "Name must have at most 100 characters.")
    private String name;

    private String description;

    private Boolean active;

    // Mandatory when the template is created; ignored on update.
    @Valid
    private List<TemplateStageDTO> stages;
}
