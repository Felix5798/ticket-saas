package org.example.repository;

import org.example.entity.LogisticsShipmentEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.Optional;

public interface LogisticsShipmentRepository extends JpaRepository<LogisticsShipmentEntity, Long>,
        JpaSpecificationExecutor<LogisticsShipmentEntity> {

    Optional<LogisticsShipmentEntity> findByTicketId(Long ticketId);
}
