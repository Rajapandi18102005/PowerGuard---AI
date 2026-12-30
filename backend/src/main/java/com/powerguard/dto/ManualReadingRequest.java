
package com.powerguard.dto;

import java.time.LocalDateTime;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

public record ManualReadingRequest(

        @NotBlank(message = "Lab code is required")
        String labCode,

        @NotNull(message = "Power consumption is required")
        @PositiveOrZero(message = "Power must be zero or greater")
        @Max(value = 1000000, message = "Power cannot exceed 1,000,000 W")
        Double powerW,

        @PositiveOrZero(message = "Energy must be zero or greater")
        Double energyKwh,

        LocalDateTime recordedAt

) {
}
