package com.agrifresh.dto;

import com.agrifresh.entity.enums.ReadingSource;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class EnvironmentalReadingRequest {

    @NotNull(message = "Crop batch is required")
    private UUID cropBatchId;

    @DecimalMin(value = "-50.0", message = "Temperature must be >= -50 C")
    @DecimalMax(value = "80.0", message = "Temperature must be <= 80 C")
    private BigDecimal temperatureC;

    @DecimalMin(value = "0.0", message = "Humidity must be >= 0%")
    @DecimalMax(value = "100.0", message = "Humidity must be <= 100%")
    private BigDecimal humidityPct;

    @NotNull(message = "Reading source is required")
    private ReadingSource source;

    /** Optional: defaults to the moment the reading is submitted if omitted. */
    @PastOrPresent(message = "Recorded-at cannot be in the future")
    private Instant recordedAt;
}
