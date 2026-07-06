package com.bolgen.controller;

import com.bolgen.dto.CompanyDto;
import com.bolgen.dto.CreateCompanyRequest;
import com.bolgen.entity.Company;
import com.bolgen.entity.enums.Role;
import com.bolgen.service.CompanyService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin/companies")
@RequiredArgsConstructor
public class CompanyController {

    private final CompanyService companyService;

    // Only ADMIN can list all companies
    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping
    public ResponseEntity<List<CompanyDto>> getCompanies() {
        return ResponseEntity.ok(companyService.getAllCompanies());
    }

    // Any authenticated user — returns companies they belong to
    @GetMapping("/mine")
    public ResponseEntity<List<CompanyDto>> getMyCompanies(
            @AuthenticationPrincipal UserDetails userDetails) {
        return ResponseEntity.ok(companyService.getCompaniesForUser(userDetails.getUsername()));
    }

    // Only ADMIN can create a new company
    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping
    public ResponseEntity<CompanyDto> createCompany(@Valid @RequestBody CreateCompanyRequest request) {
        Company company = companyService.createCompany(request);
        return ResponseEntity.ok(new CompanyDto(company.getId(), company.getName(), company.getCode()));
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
