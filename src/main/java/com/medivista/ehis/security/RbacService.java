package com.medivista.ehis.security;

import com.medivista.ehis.security.OAuthProviderRegistry.Provider;
import org.springframework.stereotype.Service;

import java.util.Set;

/**
 * Role-based access control service — maps clinical roles to module permissions.
 */
@Service("clinicalRbacService")
public class RbacService {

    private static final Set<String> ADMIN_ROLES = Set.of("ROLE_ADMIN", "ROLE_SUPERUSER");
    private static final Set<String> CLINICAL_ROLES = Set.of("ROLE_PHYSICIAN", "ROLE_NURSE", "ROLE_PHARMACIST");

    public boolean canAccessModule(Set<String> roles, String module) {
        if (roles.stream().anyMatch(ADMIN_ROLES::contains)) {
            return true;
        }
        if (module.equals("admin") || module.equals("audit")) {
            return roles.stream().anyMatch(ADMIN_ROLES::contains);
        }
        return roles.stream().anyMatch(CLINICAL_ROLES::contains);
    }

    public boolean canConfigureOAuth(Set<String> roles) {
        return roles.stream().anyMatch(ADMIN_ROLES::contains);
    }

    public boolean canImportClinicalPackage(Set<String> roles, String format) {
        if (roles.stream().anyMatch(ADMIN_ROLES::contains)) return true;
        return switch (format) {
            case "map", "timeline", "notes" -> roles.contains("ROLE_PHYSICIAN") || roles.contains("ROLE_NURSE");
            case "lisresult", "imaging" -> roles.contains("ROLE_PHYSICIAN") || roles.contains("ROLE_LAB");
            case "prescription" -> roles.contains("ROLE_PHARMACIST") || roles.contains("ROLE_PHYSICIAN");
            case "claim" -> roles.contains("ROLE_BILLING");
            default -> false;
        };
    }

}
