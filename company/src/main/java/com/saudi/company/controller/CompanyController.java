package com.saudi.company.controller;

import com.saudi.common.enums.Role;
import com.saudi.company.model.Company;
import com.saudi.company.services.CompanyService;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/company")
public class CompanyController {

    private final CompanyService companyService;

    public CompanyController(CompanyService companyService) {
        this.companyService = companyService;
    }

    @RequestMapping(value = "/add" , method = RequestMethod.POST)
    public Company createCompany(@RequestBody Company company) {
        return companyService.createCompany(company);
    }

    @GetMapping("/{id}")
    public Company getById(@PathVariable UUID id) {
        return companyService.getCompany(id);
    }

    @PostMapping("/{companyId}/grant")
    public void grantPermission(@PathVariable UUID companyId,
                                @RequestParam UUID userId,
                                @RequestParam String role,
                                @RequestParam String permission) {
        companyService.grantPermission(companyId,
                userId, Role.valueOf(role), permission);
    }


}
