package mx.edu.utez.dentalflow.controller.Dtos;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalTime;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class DentistScheduleDTO {
    // 1 = Monday ... 7 = Sunday (java.time.DayOfWeek)
    @NotNull(message = "Weekday is mandatory.")
    @Min(value = 1, message = "Weekday must be between 1 (Monday) and 7 (Sunday).")
    @Max(value = 7, message = "Weekday must be between 1 (Monday) and 7 (Sunday).")
    private Byte weekday;

    @NotNull(message = "Start time is mandatory.")
    private LocalTime startTime;

    @NotNull(message = "End time is mandatory.")
    private LocalTime endTime;
}
