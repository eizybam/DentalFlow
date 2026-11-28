package mx.edu.utez.dentalflow.controller.Dtos;

import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class CancelPlanDTO {
    @Size(max = 255, message = "Cancel reason must have at most 255 characters.")
    private String reason;
}
