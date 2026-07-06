package com.bolgen.controller;

import com.bolgen.dto.CreateCompanyRequest;
import com.bolgen.entity.Company;
import com.bolgen.entity.enums.Role;
import com.bolgen.service.CompanyService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/companies")
@RequiredArgsConstructor
public class CompanyController {

    private final CompanyService companyService;

    // Only ADMIN can create a new company
    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping
    public ResponseEntity<String> createCompany(@Valid @RequestBody CreateCompanyRequest request) {
        Company company = companyService.createCompany(request);
        return ResponseEntity.ok("Company created with id: " + company.getId());
    }

    // Only ADMIN can add a user to a company
    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/{companyId}/users")
    public ResponseEntity<String> addUser(
            @PathVariable Long companyId,
            @RequestParam String email,
            @RequestParam(defaultValue = "USER") Role role) {
        companyService.addUserToCompany(companyId, email, role);
        return ResponseEntity.ok("User added to company successfully");
    }
}
