package com.bolgen.entity;

import com.bolgen.entity.enums.BolStatus;
import com.bolgen.entity.enums.PdfStatus;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(name = "bol_records",
       uniqueConstraints = {
           @UniqueConstraint(columnNames = {"company_id", "bol_number"}),
           @UniqueConstraint(columnNames = {"company_id", "numeric_number"})
       })
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BolRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "company_id", nullable = false)
    private Company company;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "generated_by_user_id", nullable = false)
    private User generatedByUser;

    // Full BOL number string e.g. "BOL-000025"
    @Column(name = "bol_number", nullable = false)
    private String bolNumber;

    // Raw integer part e.g. 25 — used for safe sequence locking
    @Column(name = "numeric_number", nullable = false)
    private Integer numericNumber;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    @Builder.Default
    private BolStatus status = BolStatus.ACTIVE;

    // Filesystem path to the generated 3-page PDF
    private String pdfPath;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    @Builder.Default
    private PdfStatus pdfStatus = PdfStatus.PENDING;

    @CreationTimestamp
    @Column(updatable = false)
    private LocalDateTime generatedAt;

    private LocalDateTime voidedAt;

    private String voidReason;

    // JSON-serialized BolGenerateRequest — full form data stored for audit / reprint
    @Column(name = "form_data_json", columnDefinition = "TEXT")
    private String formDataJson;
}
