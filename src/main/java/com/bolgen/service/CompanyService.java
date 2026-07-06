package com.bolgen.service;

import com.bolgen.dto.CompanyDto;
import com.bolgen.dto.CreateCompanyRequest;
import com.bolgen.entity.*;
import com.bolgen.entity.enums.Role;
import com.bolgen.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class CompanyService {

    private final CompanyRepository companyRepository;
    private final BolSequenceRepository bolSequenceRepository;
    private final CompanyUserRepository companyUserRepository;
    private final UserRepository userRepository;

    public List<CompanyDto> getAllCompanies() {
        return companyRepository.findAll()
                .stream()
                .map(c -> new CompanyDto(c.getId(), c.getName(), c.getCode()))
                .toList();
    }

    public List<CompanyDto> getCompaniesForUser(String email) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found"));
        return companyUserRepository.findByUserId(user.getId())
                .stream()
                .map(cu -> new CompanyDto(cu.getCompany().getId(), cu.getCompany().getName(), cu.getCompany().getCode()))
                .toList();
    }

    @Transactional
    public Company createCompany(CreateCompanyRequest request) {
        // Save company
        Company company = companyRepository.save(
                Company.builder()
                        .name(request.getName())
                        .code(request.getCode())
                        .build()
        );

        // Auto-create a BOL sequence for this company
        bolSequenceRepository.save(
                BolSequence.builder()
                        .company(company)
                        .prefix(request.getCode())
                        .nextNumber(request.getStartingNumber())
                        .padding(request.getPadding())
                        .build()
        );

        return company;
    }

    @Transactional
    public CompanyUser addUserToCompany(Long companyId, String email, Role role) {
        Company company = companyRepository.findById(companyId)
                .orElseThrow(() -> new RuntimeException("Company not found"));

        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found with email: " + email));

        if (companyUserRepository.existsByCompanyIdAndUserId(companyId, user.getId())) {
            throw new RuntimeException("User already belongs to this company");
        }

        return companyUserRepository.save(
                CompanyUser.builder()
                        .company(company)
                        .user(user)
                        .role(role)
                        .build()
        );
    }
}
