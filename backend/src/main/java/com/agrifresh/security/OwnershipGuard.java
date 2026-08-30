package com.agrifresh.security;

import org.springframework.security.access.AccessDeniedException;

import java.util.UUID;

/**
 * Central enforcement point for per-resource ownership checks (Farm, CropBatch,
 * BatchImage, EnvironmentalReading).
 *
 * WHY THIS EXISTS: role-based access control (@PreAuthorize("hasRole(...)")) is not
 * enough on its own for this domain, because two users can share the same role
 * (FARMER) yet must never be able to read or modify each other's data. Every
 * Farm/CropBatch/BatchImage/EnvironmentalReading is scoped to the farmer who owns it
 * (directly, or transitively via the farm/batch it belongs to). This class is the
 * single place that decides "is the currently authenticated principal allowed to
 * touch this specific resource instance", so that check is applied uniformly by
 * every Phase 3 service rather than being re-implemented (and potentially
 * forgotten) in each controller/service method.
 *
 * ADMIN is granted a deliberate bypass: administrators need to be able to
 * investigate/support any farmer's data, mirroring the existing
 * hasRole("ADMIN") carve-out already used for /api/admin/**.
 */
public final class OwnershipGuard {

    private OwnershipGuard() {
    }

    /**
     * Throws {@link AccessDeniedException} unless the given principal IS the owner
     * of the resource (by user id) or holds ROLE_ADMIN.
     *
     * @param resourceOwnerId the id of the user who owns the resource being accessed
     * @param principal       the currently authenticated user
     */
    public static void checkOwnerOrAdmin(UUID resourceOwnerId, CustomUserDetails principal) {
        if (resourceOwnerId == null || principal == null) {
            throw new AccessDeniedException("You do not have permission to access this resource");
        }

        boolean isOwner = resourceOwnerId.equals(principal.getId());
        boolean isAdmin = principal.getAuthorities().stream()
                .anyMatch(authority -> "ROLE_ADMIN".equals(authority.getAuthority()));

        if (!isOwner && !isAdmin) {
            throw new AccessDeniedException("You do not have permission to access this resource");
        }
    }
}
