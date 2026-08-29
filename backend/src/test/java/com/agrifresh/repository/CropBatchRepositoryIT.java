package com.agrifresh.repository;

import com.agrifresh.entity.CropBatch;
import com.agrifresh.entity.CropProfile;
import com.agrifresh.entity.Farm;
import com.agrifresh.entity.Role;
import com.agrifresh.entity.User;
import com.agrifresh.entity.enums.BatchStatus;
import com.agrifresh.entity.enums.MaturityStage;
import com.agrifresh.entity.enums.PackagingType;
import com.agrifresh.entity.enums.QuantityUnit;
import com.agrifresh.entity.enums.StorageType;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class CropBatchRepositoryIT extends AbstractMySQLIntegrationTest {

    @Autowired private UserRepository userRepository;
    @Autowired private RoleRepository roleRepository;
    @Autowired private FarmRepository farmRepository;
    @Autowired private CropProfileRepository cropProfileRepository;
    @Autowired private CropBatchRepository cropBatchRepository;

    @Test
    void canPersistAndRetrieveACropBatchWithAllRelationships() {
        Role farmerRole = roleRepository.findByName("FARMER").orElseThrow();

        User farmer = new User();
        farmer.setFullName("Test Farmer");
        farmer.setPhoneNumber("+919999900001");
        farmer.setPreferredLanguage("te");
        farmer.setRoles(Set.of(farmerRole));
        farmer = userRepository.save(farmer);

        Farm farm = new Farm();
        farm.setOwner(farmer);
        farm.setName("Test Farm");
        farm.setVillage("Test Village");
        farm.setDistrict("Test District");
        farm.setState("Telangana");
        farm = farmRepository.save(farm);

        CropProfile tomato = cropProfileRepository.findByCropKey("TOMATO").orElseThrow();

        CropBatch batch = new CropBatch();
        batch.setBatchCode("AF-TOM-2026-000001");
        batch.setFarm(farm);
        batch.setCropProfile(tomato);
        batch.setQuantity(new BigDecimal("500.00"));
        batch.setUnit(QuantityUnit.KG);
        batch.setHarvestDate(LocalDate.now());
        batch.setMaturityStage(MaturityStage.RIPE);
        batch.setStorageType(StorageType.SHADED);
        batch.setPackagingType(PackagingType.CRATE);
        batch.setVisibleDamage(false);
        batch.setStatus(BatchStatus.ACTIVE);
        batch.setCreatedBy(farmer);

        CropBatch saved = cropBatchRepository.save(batch);

        assertThat(saved.getId()).isNotNull();
        assertThat(saved.getCreatedAt()).isNotNull();

        Optional<CropBatch> reloaded = cropBatchRepository.findByBatchCode("AF-TOM-2026-000001");
        assertThat(reloaded).isPresent();
        assertThat(reloaded.get().getFarm().getName()).isEqualTo("Test Farm");
        assertThat(reloaded.get().getCropProfile().getCropKey()).isEqualTo("TOMATO");
        assertThat(reloaded.get().getCreatedBy().getPhoneNumber()).isEqualTo("+919999900001");

        List<CropBatch> activeBatches = cropBatchRepository.findByStatus(BatchStatus.ACTIVE);
        assertThat(activeBatches).extracting(CropBatch::getBatchCode).contains("AF-TOM-2026-000001");
    }

    @Test
    void batchCodeMustBeUnique() {
        Role farmerRole = roleRepository.findByName("FARMER").orElseThrow();
        User farmer = new User();
        farmer.setFullName("Another Farmer");
        farmer.setPhoneNumber("+919999900002");
        farmer.setRoles(Set.of(farmerRole));
        farmer = userRepository.save(farmer);

        Farm farm = new Farm();
        farm.setOwner(farmer);
        farm.setName("Another Farm");
        farm = farmRepository.save(farm);

        CropProfile mango = cropProfileRepository.findByCropKey("MANGO").orElseThrow();

        CropBatch first = new CropBatch();
        first.setBatchCode("AF-MAN-2026-000001");
        first.setFarm(farm);
        first.setCropProfile(mango);
        first.setQuantity(new BigDecimal("100.00"));
        first.setUnit(QuantityUnit.KG);
        first.setHarvestDate(LocalDate.now());
        first.setStatus(BatchStatus.ACTIVE);
        first.setCreatedBy(farmer);
        cropBatchRepository.saveAndFlush(first);

        CropBatch duplicate = new CropBatch();
        duplicate.setBatchCode("AF-MAN-2026-000001");
        duplicate.setFarm(farm);
        duplicate.setCropProfile(mango);
        duplicate.setQuantity(new BigDecimal("50.00"));
        duplicate.setUnit(QuantityUnit.KG);
        duplicate.setHarvestDate(LocalDate.now());
        duplicate.setStatus(BatchStatus.ACTIVE);
        duplicate.setCreatedBy(farmer);

        org.junit.jupiter.api.Assertions.assertThrows(
                org.springframework.dao.DataIntegrityViolationException.class,
                () -> cropBatchRepository.saveAndFlush(duplicate)
        );
    }
}
