package com.bolgen.controller;

import com.bolgen.dto.BolGenerateRequest;
import com.bolgen.dto.BolRecordResponse;
import com.bolgen.dto.VoidBolRequest;
import com.bolgen.service.BolService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/companies/{companyId}/bols")
@RequiredArgsConstructor
public class BolController {

    private final BolService bolService;

    @PostMapping("/generate")
    public ResponseEntity<BolRecordResponse> generate(
            @PathVariable Long companyId,
            @Valid @RequestBody BolGenerateRequest request,
            @AuthenticationPrincipal UserDetails userDetails) {
        return ResponseEntity.ok(bolService.generateBol(companyId, userDetails.getUsername(), request));
    }

    @GetMapping
    public ResponseEntity<List<BolRecordResponse>> getHistory(@PathVariable Long companyId) {
        return ResponseEntity.ok(bolService.getBolHistory(companyId));
    }

    // Only ADMIN users can void a BOL
    @PreAuthorize("hasRole('ADMIN')")
    @PatchMapping("/{bolId}/void")
    public ResponseEntity<BolRecordResponse> voidBol(
            @PathVariable Long companyId,
            @PathVariable Long bolId,
            @Valid @RequestBody VoidBolRequest request,
            @AuthenticationPrincipal UserDetails userDetails) {
        return ResponseEntity.ok(
                bolService.voidBol(companyId, bolId, request.getReason(), userDetails.getUsername()));
    }

    // Returns the PDF file as a downloadable response
    @GetMapping("/{bolId}/pdf")
    public ResponseEntity<Resource> downloadPdf(
            @PathVariable Long companyId,
            @PathVariable Long bolId) {

        String pdfPath = bolService.getPdfPath(companyId, bolId);
        Resource resource = new FileSystemResource(pdfPath);

        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"" + resource.getFilename() + "\"")
                .body(resource);
    }
}
