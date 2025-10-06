package com.saudi.company.services;

import com.saudi.common.enums.Role;
import com.saudi.company.model.Company;
import com.saudi.company.model.CompanyPermission;
import com.saudi.company.repository.CompanyPermissionRepository;
import com.saudi.company.repository.CompanyRepository;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class CompanyServiceImp implements CompanyService {

    private final CompanyRepository companyRepository;
    private final CompanyPermissionRepository permissionRepository;
    private final AuthGrpcClient authClient;

    public CompanyServiceImp(CompanyRepository companyRepository,
                             CompanyPermissionRepository permissionRepository,
                             AuthGrpcClient authClient) {
        this.companyRepository = companyRepository;
        this.permissionRepository = permissionRepository;
        this.authClient = authClient;
    }

    @Override
    public Company createCompany(Company company) {
        String userId = getCurrentUserId();
        List<String> roles = getCurrentUserRoles();
        if (!roles.contains("superAdmin") && !roles.contains("admin")) {
            throw new SecurityException("No permission to create company");
        }
        company.setCreatedByUserId(userId);
        return companyRepository.save(company);
    }

    @Override
    public void grantPermission(UUID companyId, UUID userId, Role role,String permission) {
        String grantorRoles = getCurrentUserId();

        Company company = companyRepository.findById(companyId)
                .orElseThrow(() -> new RuntimeException("Company not found"));
        if (!grantorRoles.contains("superAdmin")) {
            throw new SecurityException("Only superAdmin can grant roles");
        }

        CompanyPermission companyPermission = new CompanyPermission();
        companyPermission.setCompany(company);
        companyPermission.setUserId(userId);
        companyPermission.setRole(role);
        companyPermission.setPermissionType(permission);
        companyPermission.setGrantedBy(grantorRoles);

        permissionRepository.save(companyPermission);
    }

    public List<Company> getAllCompanies() {
        String userId = getCurrentUserId();
        List<String> roles = getCurrentUserRoles();

        if (roles.contains("SUPERADMIN")) {
            return companyRepository.findAll();
        } else if (roles.contains("ADMIN")) {
            return companyRepository.findByCreatedByUserId(userId);
        } else {
            return companyRepository.findByCompanyUsersUserId(userId);
        }
    }

    @Override
    public Company getCompany(UUID companyId) {
        String userId = getCurrentUserId();
        List<String> roles = getCurrentUserRoles();

        Company company = companyRepository.findById(companyId)
                .orElseThrow(() -> new RuntimeException("Company not found"));

        if (roles.contains("SUPERADMIN") ||
                company.getCreatedByUserId().equals(userId) ||
                company.getCompanyUsers().stream().anyMatch(cu -> cu.getUserId().equals(userId))) {
            return company;
        }

        throw new RuntimeException("Access denied to this company");
    }

    private List<String> getCurrentUserRoles() {
        Jwt jwt = (Jwt) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        return (List<String>) ((Map<String, Object>) jwt.getClaims()
                .getOrDefault("realm_access", Map.of()))
                .getOrDefault("roles", List.of());
    }

    private String getCurrentUserId() {
        Jwt jwt = (Jwt) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        return jwt.getSubject();
    }
}
