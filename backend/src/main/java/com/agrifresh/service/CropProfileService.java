package com.agrifresh.service;

import com.agrifresh.dto.CropProfileResponse;

import java.util.List;
import java.util.UUID;

/**
 * Read-only access to crop profiles. Crop profiles are shared, seeded reference data
 * (see db/migration + db/devdata), not owned by any individual user, so no ownership
 * checks apply here - any authenticated user may view them.
 */
public interface CropProfileService {

    List<CropProfileResponse> listActiveCropProfiles();

    CropProfileResponse getCropProfile(UUID id);

    CropProfileResponse getCropProfileByKey(String cropKey);
}
