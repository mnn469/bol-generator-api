package com.bolgen.repository;

import com.bolgen.entity.BolRecord;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface BolRecordRepository extends JpaRepository<BolRecord, Long> {

    List<BolRecord> findByCompanyIdOrderByGeneratedAtDesc(Long companyId);
}
