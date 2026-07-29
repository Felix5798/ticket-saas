package org.example.repository;

import org.example.entity.TicketApprovalLogEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TicketApprovalLogRepository extends JpaRepository<TicketApprovalLogEntity, Long> {

    List<TicketApprovalLogEntity> findByTicketIdOrderByCreatedAtAscLogIdAsc(Long ticketId);
}
