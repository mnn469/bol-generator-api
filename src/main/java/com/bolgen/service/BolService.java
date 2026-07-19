package com.bolgen.service;

import com.bolgen.dto.BolGenerateRequest;
import com.bolgen.dto.BolRecordResponse;
import com.bolgen.entity.*;
import com.bolgen.entity.enums.BolStatus;
import com.bolgen.entity.enums.PdfStatus;
import com.bolgen.repository.*;
import com.bolgen.util.pdf.PdfService;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class BolService {

    private final BolSequenceRepository bolSequenceRepository;
    private final BolRecordRepository bolRecordRepository;
    private final CompanyRepository companyRepository;
    private final CompanyUserRepository companyUserRepository;
    private final UserRepository userRepository;
    private final AuditLogRepository auditLogRepository;
    private final TemplateService templateService;
    private final PdfService pdfService;
    private final ObjectMapper objectMapper;

    @Transactional
    public BolRecordResponse generateBol(Long companyId, String userEmail, BolGenerateRequest formData) {

        // Step 1: Verify company exists
        Company company = companyRepository.findById(companyId)
                .orElseThrow(() -> new RuntimeException("Company not found"));

        // Step 2: Load the requesting user
        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new RuntimeException("User not found"));

        // Step 3: Verify user belongs to this company
        if (!companyUserRepository.existsByCompanyIdAndUserId(companyId, user.getId())) {
            throw new RuntimeException("User does not belong to this company");
        }

        // Step 4: Fetch sequence with PESSIMISTIC WRITE lock (SELECT FOR UPDATE)
        BolSequence sequence = bolSequenceRepository
                .findByCompanyIdWithLock(companyId)
                .orElseThrow(() -> new RuntimeException("BOL sequence not configured for this company"));

        // Step 5: Read current number and format the BOL string
        int assignedNumber = sequence.getNextNumber();
        String formatted = String.format("%0" + sequence.getPadding() + "d", assignedNumber);
        String bolNumber = sequence.getPrefix() + "-" + formatted;

        // Step 6: Increment the sequence for next time
        sequence.setNextNumber(assignedNumber + 1);
        bolSequenceRepository.save(sequence);

        // Step 7: Save BOL record BEFORE generating PDF — number is locked in
        String formDataJson = null;
        try {
            formDataJson = objectMapper.writeValueAsString(formData);
        } catch (Exception e) {
            log.warn("Could not serialize form data for BOL {}: {}", bolNumber, e.getMessage());
        }

        BolRecord record = bolRecordRepository.save(
                BolRecord.builder()
                        .company(company)
                        .generatedByUser(user)
                        .bolNumber(bolNumber)
                        .numericNumber(assignedNumber)
                        .status(BolStatus.ACTIVE)
                        .pdfStatus(PdfStatus.PENDING)
                        .formDataJson(formDataJson)
                        .build()
        );

        // Step 8: Write to audit log
        auditLogRepository.save(
                AuditLog.builder()
                        .company(company)
                        .user(user)
                        .bolRecord(record)
                        .action("GENERATED")
                        .build()
        );

        // Step 9: Generate the 3-page PDF
        // This happens AFTER the record is saved and sequence committed
        // If PDF fails, record still exists with pdfStatus = FAILED — number not reused
        try {
            String pdfPath = pdfService.generateBolPdf(formData, bolNumber, companyId);
            record.setPdfPath(pdfPath);
            record.setPdfStatus(PdfStatus.READY);
            bolRecordRepository.save(record);
        } catch (Exception e) {
            log.error("PDF generation failed for BOL {}: {}", bolNumber, e.getMessage());
            record.setPdfStatus(PdfStatus.FAILED);
            bolRecordRepository.save(record);
        }

        log.info("Generated BOL: {} for company: {} by user: {}", bolNumber, company.getName(), userEmail);
        return BolRecordResponse.from(record);
    }

    public List<BolRecordResponse> getBolHistory(Long companyId) {
        return bolRecordRepository
                .findByCompanyIdOrderByGeneratedAtDesc(companyId)
                .stream()
                .map(BolRecordResponse::from)
                .toList();
    }

    @Transactional
    public BolRecordResponse voidBol(Long companyId, Long bolId, String voidReason, String userEmail) {
        BolRecord record = bolRecordRepository.findById(bolId)
                .orElseThrow(() -> new RuntimeException("BOL record not found"));

        if (!record.getCompany().getId().equals(companyId)) {
            throw new RuntimeException("BOL does not belong to this company");
        }

        if (record.getStatus() == BolStatus.VOIDED) {
            throw new RuntimeException("BOL is already voided");
        }

        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new RuntimeException("User not found"));

        record.setStatus(BolStatus.VOIDED);
        record.setVoidedAt(java.time.LocalDateTime.now());
        record.setVoidReason(voidReason);
        bolRecordRepository.save(record);

        auditLogRepository.save(AuditLog.builder()
                .company(record.getCompany())
                .user(user)
                .bolRecord(record)
                .action("VOIDED")
                .build());

        return BolRecordResponse.from(record);
    }

    public String getPdfPath(Long companyId, Long bolId) {
        BolRecord record = bolRecordRepository.findById(bolId)
                .orElseThrow(() -> new RuntimeException("BOL record not found"));

        if (!record.getCompany().getId().equals(companyId)) {
            throw new RuntimeException("BOL does not belong to this company");
        }

        if (record.getPdfStatus() != PdfStatus.READY || record.getPdfPath() == null) {
            throw new RuntimeException("PDF is not available for this BOL");
        }

        return record.getPdfPath();
    }
}
