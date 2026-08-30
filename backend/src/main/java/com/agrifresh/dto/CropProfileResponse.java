package com.agrifresh.dto;

import com.agrifresh.entity.enums.SensitivityLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CropProfileResponse {

    private UUID id;
    private String cropKey;
    private String displayName;
    private String category;
    private BigDecimal preferredTempMinC;
    private BigDecimal preferredTempMaxC;
    private BigDecimal preferredHumidityMinPct;
    private BigDecimal preferredHumidityMaxPct;
    private SensitivityLevel temperatureSensitivity;
    private SensitivityLevel humiditySensitivity;
    private SensitivityLevel damageSensitivity;
    private Integer qualityLifeMinDays;
    private Integer qualityLifeMaxDays;
    private String storageGuidance;
    private String transportGuidance;
    private BigDecimal riskThresholdWatch;
    private BigDecimal riskThresholdActSoon;
    private BigDecimal riskThresholdActNow;
    private boolean active;
}
