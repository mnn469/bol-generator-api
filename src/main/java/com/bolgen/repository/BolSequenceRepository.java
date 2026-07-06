package com.bolgen.repository;

import com.bolgen.entity.BolSequence;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import java.util.Optional;

public interface BolSequenceRepository extends JpaRepository<BolSequence, Long> {

    // PESSIMISTIC_WRITE = SELECT FOR UPDATE
    // Locks this row until the transaction commits
    // Any other thread trying to fetch the same row will WAIT
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT s FROM BolSequence s WHERE s.company.id = :companyId")
    Optional<BolSequence> findByCompanyIdWithLock(Long companyId);
}
