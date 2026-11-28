package mx.edu.utez.dentalflow.controller.Dtos;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class OfficeDTO {
    @NotBlank(message = "Name is mandatory.")
    @Size(max = 50, message = "Name must have at most 50 characters.")
    private String name;

    @Size(max = 150, message = "Description must have at most 150 characters.")
    private String description;

    private Boolean active;
}
