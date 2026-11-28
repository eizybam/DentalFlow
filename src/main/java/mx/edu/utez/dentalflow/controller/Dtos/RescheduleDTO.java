package mx.edu.utez.dentalflow.controller.Dtos;

import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class RescheduleDTO {
    @NotNull(message = "Start date and time is mandatory.")
    @Future(message = "Start date and time must be in the future.")
    private LocalDateTime startsAt;
}
