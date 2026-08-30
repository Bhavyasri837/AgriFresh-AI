package com.agrifresh.dto;

import com.agrifresh.entity.enums.ReadingSource;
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
public class EnvironmentalReadingResponse {

    private UUID id;
    private UUID cropBatchId;
    private BigDecimal temperatureC;
    private BigDecimal humidityPct;
    private ReadingSource source;
    private Instant recordedAt;
    private Instant createdAt;
}
