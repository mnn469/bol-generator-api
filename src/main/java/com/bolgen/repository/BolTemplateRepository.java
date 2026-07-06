package com.bolgen.repository;

import com.bolgen.entity.BolTemplate;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.Optional;

public interface BolTemplateRepository extends JpaRepository<BolTemplate, Long> {

    @Query("SELECT t FROM BolTemplate t WHERE t.company.id = :companyId AND t.active = true")
    Optional<BolTemplate> findActiveByCompanyId(Long companyId);
}
