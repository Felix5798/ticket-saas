package org.example.repository;

import org.example.entity.FinanceRecordEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.Optional;

public interface FinanceRecordRepository extends JpaRepository<FinanceRecordEntity, Long>,
        JpaSpecificationExecutor<FinanceRecordEntity> {

    Optional<FinanceRecordEntity> findByTicketId(Long ticketId);
}
