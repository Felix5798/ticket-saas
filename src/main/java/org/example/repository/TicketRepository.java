package org.example.repository;

import org.example.entity.TicketEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.List;

public interface TicketRepository extends JpaRepository<TicketEntity, Long>, JpaSpecificationExecutor<TicketEntity> {

    List<TicketEntity> findByOrderIdOrderByCreatedAtDesc(Long orderId);

    long countByOrderIdAndTicketStatusNot(Long orderId, String ticketStatus);
}
