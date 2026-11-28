package mx.edu.utez.dentalflow.controller.Dtos;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class DentistDTO {
    @NotNull(message = "User ID is mandatory.")
    @Positive(message = "User ID must be greater than 0.")
    private Integer userId;

    @Size(max = 100, message = "Specialty must have at most 100 characters.")
    private String specialty;

    @NotBlank(message = "License number is mandatory.")
    @Size(max = 20, message = "License number must have at most 20 characters.")
    private String licenseNumber;

    private Boolean active;
}
