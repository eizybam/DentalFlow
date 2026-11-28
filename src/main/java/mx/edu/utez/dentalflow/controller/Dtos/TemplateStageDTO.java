package mx.edu.utez.dentalflow.controller.Dtos;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class TemplateStageDTO {
    @NotNull(message = "Stage order is mandatory.")
    @Positive(message = "Stage order must be greater than 0.")
    private Byte stageOrder;

    @NotBlank(message = "Stage name is mandatory.")
    @Size(max = 100, message = "Stage name must have at most 100 characters.")
    private String name;

    @NotNull(message = "Estimated minutes are mandatory.")
    @Positive(message = "Estimated minutes must be greater than 0.")
    private Short estimatedMinutes;

    @NotNull(message = "Price is mandatory.")
    @DecimalMin(value = "0.00", message = "Price can not be negative.")
    @Digits(integer = 8, fraction = 2, message = "Price must have at most 8 integer digits and 2 decimals.")
    private BigDecimal price;
}
