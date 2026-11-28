package mx.edu.utez.dentalflow.controller.Dtos;

import jakarta.validation.constraints.Email;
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
public class UserDTO {
    @NotNull(message = "Role ID is mandatory.")
    @Positive(message = "Role ID must be greater than 0.")
    private Integer roleId;

    @NotBlank(message = "First name is mandatory.")
    @Size(max = 80, message = "First name must have at most 80 characters.")
    private String firstName;

    @NotBlank(message = "Last name is mandatory.")
    @Size(max = 100, message = "Last name must have at most 100 characters.")
    private String lastName;

    @NotBlank(message = "Email is mandatory.")
    @Email(message = "Email format is not valid.")
    @Size(max = 120, message = "Email must have at most 120 characters.")
    private String email;

    @Size(min = 8, message = "Password must have at least 8 characters.")
    private String password;

    private Boolean active;
}
