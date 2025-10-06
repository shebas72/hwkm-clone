package com.saudi.company.model;

import com.saudi.common.enums.Role;
import jakarta.persistence.*;
import lombok.*;

import java.util.UUID;

@Entity
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CompanyUser {

    @Id
    @GeneratedValue
    private UUID id;

    private String userId;  // comes from Keycloak subject (UUID string)

    @Enumerated(EnumType.STRING)
    private Role role;  // CEO, CTO, INVESTOR, etc.

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "company_id")
    private Company company;
}

