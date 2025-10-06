package com.saudi.company.services;

import com.saudi.common.enums.Role;
import com.saudi.company.model.Company;

import java.util.List;
import java.util.UUID;

public interface CompanyService {

    Company createCompany(Company company);
    List<Company> getAllCompanies();
    Company getCompany(UUID id);
    void grantPermission(UUID companyId, UUID userId, Role role,String permission);
}
