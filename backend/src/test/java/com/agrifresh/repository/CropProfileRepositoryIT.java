package com.agrifresh.repository;

import com.agrifresh.entity.CropProfile;
import com.agrifresh.entity.enums.SensitivityLevel;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

class CropProfileRepositoryIT extends AbstractMySQLIntegrationTest {

    @Autowired
    private CropProfileRepository cropProfileRepository;

    @Test
    void devSeedDataContainsAllSixInitialCrops() {
        List<CropProfile> profiles = cropProfileRepository.findByActiveTrue();

        assertThat(profiles)
                .extracting(CropProfile::getCropKey)
                .containsExactlyInAnyOrder(
                        "TOMATO", "MANGO", "BANANA", "CHILLI", "BRINJAL", "LEAFY_VEGETABLES"
                );
    }

    @Test
    void tomatoProfileHasExpectedConfiguredValues() {
        Optional<CropProfile> tomato = cropProfileRepository.findByCropKey("TOMATO");

        assertThat(tomato).isPresent();
        assertThat(tomato.get().getDisplayName()).isEqualTo("Tomato");
        assertThat(tomato.get().getTemperatureSensitivity()).isEqualTo(SensitivityLevel.HIGH);
        assertThat(tomato.get().getQualityLifeMinDays()).isEqualTo(4);
        assertThat(tomato.get().getQualityLifeMaxDays()).isEqualTo(10);
    }

    @Test
    void canPersistAndRetrieveANewCropProfile() {
        CropProfile custom = new CropProfile();
        custom.setCropKey("TEST_CROP");
        custom.setDisplayName("Test Crop");
        custom.setCategory("VEGETABLE");
        custom.setTemperatureSensitivity(SensitivityLevel.LOW);
        custom.setHumiditySensitivity(SensitivityLevel.LOW);
        custom.setDamageSensitivity(SensitivityLevel.LOW);
        custom.setQualityLifeMinDays(3);
        custom.setQualityLifeMaxDays(6);
        custom.setRiskThresholdWatch(new BigDecimal("0.300"));
        custom.setRiskThresholdActSoon(new BigDecimal("0.550"));
        custom.setRiskThresholdActNow(new BigDecimal("0.750"));

        CropProfile saved = cropProfileRepository.save(custom);

        assertThat(saved.getId()).isNotNull();
        assertThat(cropProfileRepository.findByCropKey("TEST_CROP")).isPresent();
    }
}
