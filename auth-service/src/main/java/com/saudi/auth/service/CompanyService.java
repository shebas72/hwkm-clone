//package com.saudi.auth.service;
//
//import com.saudi.auth.model.Company;
//import com.saudi.auth.model.CompanyPermission;
//import com.saudi.auth.repository.CompanyRepository;
//import com.saudi.auth.repository.CompanyPermissionRepository;
//import org.springframework.security.core.context.SecurityContextHolder;
//import org.springframework.security.oauth2.jwt.Jwt;
//import org.springframework.stereotype.Service;
//
//import java.util.*;
//import java.util.UUID;
//
//@Deprecated
//public class CompanyService {
//
//    private final CompanyRepository companyRepository;
//    private final CompanyPermissionRepository permissionRepository;
//
//    public CompanyService(CompanyRepository companyRepository, CompanyPermissionRepository permissionRepository) {
//        this.companyRepository = companyRepository;
//        this.permissionRepository = permissionRepository;
//    }
//
//    public Company createCompany(String name, String details) {
//        Jwt jwt = (Jwt) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
//        UUID ownerId = UUID.fromString(jwt.getSubject());  // Get current user's ID from JWT
//
//        Company company = new Company();
//        company.setName(name);
//        company.setDetails(details);
//        company.setOwnerId(ownerId);
//        return companyRepository.save(company);
//    }
//
//    public void grantPermission(UUID companyId, UUID userId, String permissionType) {
//        Jwt jwt = (Jwt) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
//        UUID grantedBy = UUID.fromString(jwt.getSubject());  // Superadmin's ID
//
//        // Check if current user is superadmin (from JWT roles)
//        Map<String, Object> realmAccess = (Map<String, Object>) jwt.getClaims().getOrDefault("realm_access", Collections.emptyMap());
//        List<String> roles = (List<String>) realmAccess.getOrDefault("roles", Collections.emptyList());
//        if (!roles.contains("superAdmin")) {
//            throw new SecurityException("Only superadmin can grant permissions");
//        }
//
//        CompanyPermission permission = new CompanyPermission();
//        permission.setCompanyId(companyId);
//        permission.setUserId(userId);
//        permission.setPermissionType(permissionType);
//        permission.setGrantedBy(grantedBy);
//        permissionRepository.save(permission);
//    }
//
//    public Company getCompany(UUID companyId) {
//        Jwt jwt = (Jwt) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
//        UUID userId = UUID.fromString(jwt.getSubject());
//
//        Map<String, Object> realmAccess = (Map<String, Object>) jwt.getClaims().getOrDefault("realm_access", Collections.emptyMap());
//        List<String> roles = (List<String>) realmAccess.getOrDefault("roles", Collections.emptyList());
//
//        Company company = companyRepository.findById(companyId).orElseThrow(() -> new RuntimeException("Company not found"));
//        if (roles.contains("superAdmin") ||
//                company.getOwnerId().equals(userId) ||
//                permissionRepository.existsByCompanyIdAndUserIdAndPermissionType(companyId, userId, "READ") ||
//                permissionRepository.existsByCompanyIdAndUserIdAndPermissionType(companyId, userId, "WRITE")) {
//            return company;
//        }
//        throw new SecurityException("No access to this company");
//    }
//}