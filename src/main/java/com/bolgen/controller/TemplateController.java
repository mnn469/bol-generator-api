package com.bolgen.controller;

import com.bolgen.entity.BolTemplate;
import com.bolgen.service.TemplateService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/companies/{companyId}/template")
@RequiredArgsConstructor
public class TemplateController {

    private final TemplateService templateService;

    @PostMapping
    public ResponseEntity<String> uploadTemplate(
            @PathVariable Long companyId,
            @RequestParam("file") MultipartFile file,
            @RequestParam(defaultValue = "420") Float bolNumberX,
            @RequestParam(defaultValue = "720") Float bolNumberY,
            @RequestParam(defaultValue = "420") Float copyLabelX,
            @RequestParam(defaultValue = "695") Float copyLabelY) throws Exception {

        templateService.uploadTemplate(companyId, file, bolNumberX, bolNumberY, copyLabelX, copyLabelY);
        return ResponseEntity.ok("Template uploaded successfully");
    }
}
