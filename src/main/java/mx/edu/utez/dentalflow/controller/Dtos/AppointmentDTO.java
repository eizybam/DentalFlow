package mx.edu.utez.dentalflow.controller.Dtos;

import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class AppointmentDTO {
    @NotNull(message = "Patient ID is mandatory.")
    @Positive(message = "Patient ID must be greater than 0.")
    private Long patientId;

    @NotNull(message = "Dentist ID is mandatory.")
    @Positive(message = "Dentist ID must be greater than 0.")
    private Integer dentistId;

    @NotNull(message = "Office ID is mandatory.")
    @Positive(message = "Office ID must be greater than 0.")
    private Integer officeId;

    // Send planStageId for a plan stage OR treatmentId for a single treatment, never both.
    @Positive(message = "Plan stage ID must be greater than 0.")
    private Long planStageId;

    @Positive(message = "Treatment ID must be greater than 0.")
    private Integer treatmentId;

    @NotNull(message = "Start date and time is mandatory.")
    @Future(message = "Start date and time must be in the future.")
    private LocalDateTime startsAt;
}
