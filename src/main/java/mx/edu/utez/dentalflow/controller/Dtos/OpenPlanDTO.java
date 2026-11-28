package mx.edu.utez.dentalflow.controller.Dtos;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class OpenPlanDTO {
    @NotNull(message = "Template ID is mandatory.")
    @Positive(message = "Template ID must be greater than 0.")
    private Integer templateId;

    @NotNull(message = "Patient ID is mandatory.")
    @Positive(message = "Patient ID must be greater than 0.")
    private Long patientId;

    @NotNull(message = "Tooth ID is mandatory.")
    @Positive(message = "Tooth ID must be greater than 0.")
    private Integer toothId;
}
