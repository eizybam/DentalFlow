package mx.edu.utez.dentalflow.controller.Dtos;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class PatientDTO {
    @NotBlank(message = "First name is mandatory.")
    @Size(max = 80, message = "First name must have at most 80 characters.")
    private String firstName;

    @NotBlank(message = "Last name is mandatory.")
    @Size(max = 100, message = "Last name must have at most 100 characters.")
    private String lastName;

    @NotNull(message = "Birth date is mandatory.")
    @Past(message = "Birth date must be in the past.")
    private LocalDate birthDate;

    @NotBlank(message = "Phone is mandatory.")
    @Size(max = 20, message = "Phone must have at most 20 characters.")
    private String phone;

    @Email(message = "Email format is not valid.")
    @Size(max = 120, message = "Email must have at most 120 characters.")
    private String email;

    @Size(max = 255, message = "Address must have at most 255 characters.")
    private String address;
}
