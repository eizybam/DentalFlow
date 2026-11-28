package mx.edu.utez.dentalflow.controller.Dtos;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import mx.edu.utez.dentalflow.model.patientalert.AlertType;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class PatientAlertDTO {
    @NotNull(message = "Alert type is mandatory.")
    private AlertType alertType;

    @NotBlank(message = "Description is mandatory.")
    @Size(max = 255, message = "Description must have at most 255 characters.")
    private String description;
}
