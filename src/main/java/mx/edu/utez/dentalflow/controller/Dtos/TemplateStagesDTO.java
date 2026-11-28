package mx.edu.utez.dentalflow.controller.Dtos;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class TemplateStagesDTO {
    @NotEmpty(message = "At least one stage is mandatory.")
    @Valid
    private List<TemplateStageDTO> stages;
}
