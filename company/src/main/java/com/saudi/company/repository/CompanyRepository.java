package com.saudi.company.repository;

import com.saudi.company.model.Company;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface CompanyRepository extends JpaRepository<Company, UUID> {
    List<Company> findByCreatedByUserId(String userId);

    // if you already have relation with CompanyUser
    List<Company> findByCompanyUsersUserId(String userId);
}

