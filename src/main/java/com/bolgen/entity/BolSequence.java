package com.bolgen.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(name = "bol_sequences")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BolSequence {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "company_id", nullable = false, unique = true)
    private Company company;

    @Column(nullable = false, length = 10)
    @Builder.Default
    private String prefix = "BOL";

    @Column(nullable = false)
    private Integer nextNumber;

    // How many digits the number should be — pads with leading zeros
    // e.g. padding=6, number=25 → "000025"
    @Column(nullable = false)
    @Builder.Default
    private Integer padding = 6;

    @UpdateTimestamp
    private LocalDateTime updatedAt;
}
