package com.saudi.company.repository;

import com.saudi.common.enums.Role;
import com.saudi.company.model.CompanyPermission;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.UUID;
@Repository
public interface CompanyPermissionRepository extends JpaRepository<CompanyPermission, UUID> {
    boolean existsByCompanyIdAndUserIdAndPermissionType(UUID companyId, UUID userId, String permissionType);
    boolean existsByCompanyIdAndUserIdAndRole(UUID companyId, UUID userId, Role role);
}
