package com.bolgen.repository;

import com.bolgen.entity.CompanyUser;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CompanyUserRepository extends JpaRepository<CompanyUser, Long> {

    boolean existsByCompanyIdAndUserId(Long companyId, Long userId);

    List<CompanyUser> findByUserId(Long userId);
}
