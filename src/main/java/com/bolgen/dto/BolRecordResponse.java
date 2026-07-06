package com.bolgen.dto;

import com.bolgen.entity.BolRecord;
import com.bolgen.entity.enums.BolStatus;
import com.bolgen.entity.enums.PdfStatus;
import lombok.Builder;
import lombok.Getter;

import java.time.LocalDateTime;

@Getter
@Builder
public class BolRecordResponse {

    private Long id;
    private String bolNumber;
    private Integer numericNumber;
    private BolStatus status;
    private PdfStatus pdfStatus;
    private String generatedByName;
    private LocalDateTime generatedAt;

    // Maps entity → DTO (never expose entity directly to API)
    public static BolRecordResponse from(BolRecord record) {
        return BolRecordResponse.builder()
                .id(record.getId())
                .bolNumber(record.getBolNumber())
                .numericNumber(record.getNumericNumber())
                .status(record.getStatus())
                .pdfStatus(record.getPdfStatus())
                .generatedByName(record.getGeneratedByUser().getName())
                .generatedAt(record.getGeneratedAt())
                .build();
    }
}
