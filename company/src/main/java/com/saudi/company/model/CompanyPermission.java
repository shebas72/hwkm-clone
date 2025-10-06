package com.saudi.company.model;

import com.saudi.common.enums.Role;
import jakarta.persistence.*;
import lombok.Data;

import java.util.UUID;

//@Data
//@Entity
//@Table(name = "company_permissions")
//public class CompanyPermission {
//    @Id
//    @GeneratedValue(strategy = GenerationType.UUID)
//    private UUID id;
//
//    @ManyToOne
//    @JoinColumn(name = "company_id", nullable = false)
//    private Company company;
//
//    private String userId;   // from Keycloak/auth-service
//
//    @Enumerated(EnumType.STRING)
//    private Role role;       // e.g. CEO, CTO, INVESTOR
//}

@Data
@Entity
@Table(name = "company_permission")
public class CompanyPermission {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "company_id", nullable = false)
    private Company company;  // <-- Fix here

    @Column(nullable = false)
    private UUID userId; // from auth-service

    @Column(nullable = false)
    private String permissionType; // READ, WRITE

    @Enumerated(EnumType.STRING)
    private Role role; // CEO, CTO, INVESTOR, ADMIN

    @Column(nullable = false)
    private String grantedBy; // userId of the grantor
}