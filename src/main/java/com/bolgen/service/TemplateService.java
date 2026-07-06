package com.bolgen.service;

import com.bolgen.entity.BolTemplate;
import com.bolgen.entity.Company;
import com.bolgen.repository.BolTemplateRepository;
import com.bolgen.repository.CompanyRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;

@Slf4j
@Service
@RequiredArgsConstructor
public class TemplateService {

    private final BolTemplateRepository bolTemplateRepository;
    private final CompanyRepository companyRepository;

    @Value("${app.storage.templates-dir}")
    private String templatesDir;

    public BolTemplate uploadTemplate(Long companyId, MultipartFile file,
                                      Float bolNumberX, Float bolNumberY,
                                      Float copyLabelX, Float copyLabelY) throws IOException {

        Company company = companyRepository.findById(companyId)
                .orElseThrow(() -> new RuntimeException("Company not found"));

        // Resolve absolute path — relative paths from application.yml are resolved
        // from the project's working directory, not Tomcat's temp directory
        Path companyTemplateDir = Paths.get(System.getProperty("user.dir"), templatesDir, String.valueOf(companyId));
        Files.createDirectories(companyTemplateDir);

        // Save uploaded file to disk using Files.copy (works with absolute paths)
        String fileName = file.getOriginalFilename();
        Path filePath = companyTemplateDir.resolve(fileName);
        Files.copy(file.getInputStream(), filePath, StandardCopyOption.REPLACE_EXISTING);

        // Deactivate any existing active templates for this company
        bolTemplateRepository.findActiveByCompanyId(companyId)
                .ifPresent(existing -> {
                    existing.setActive(false);
                    bolTemplateRepository.save(existing);
                });

        // Save new template metadata to DB
        BolTemplate template = bolTemplateRepository.save(
                BolTemplate.builder()
                        .company(company)
                        .name(fileName)
                        .filePath(filePath.toString())
                        .active(true)
                        .bolNumberX(bolNumberX)
                        .bolNumberY(bolNumberY)
                        .copyLabelX(copyLabelX)
                        .copyLabelY(copyLabelY)
                        .build()
        );

        log.info("Template uploaded for company {}: {}", companyId, filePath);
        return template;
    }

    public BolTemplate getActiveTemplate(Long companyId) {
        return bolTemplateRepository.findActiveByCompanyId(companyId)
                .orElseThrow(() -> new RuntimeException(
                        "No active BOL template found for company. Please upload a template first."));
    }
}
