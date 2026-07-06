package com.bolgen.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(name = "bol_templates")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BolTemplate {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "company_id", nullable = false)
    private Company company;

    @Column(nullable = false)
    private String name;

    // Path to the blank BOL PDF file on disk
    @Column(nullable = false)
    private String filePath;

    @Column(nullable = false)
    @Builder.Default
    private Boolean active = true;

    // X,Y coordinates on the PDF page where BOL number text is stamped
    @Column(nullable = false)
    @Builder.Default
    private Float bolNumberX = 420f;

    @Column(nullable = false)
    @Builder.Default
    private Float bolNumberY = 720f;

    // X,Y coordinates where copy label (SHIPPER COPY etc.) is stamped
    @Column(nullable = false)
    @Builder.Default
    private Float copyLabelX = 420f;

    @Column(nullable = false)
    @Builder.Default
    private Float copyLabelY = 695f;

    @CreationTimestamp
    @Column(updatable = false)
    private LocalDateTime createdAt;
}
