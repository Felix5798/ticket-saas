package org.example.repository;

import org.example.entity.TicketItemEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;

public interface TicketItemRepository extends JpaRepository<TicketItemEntity, Long> {

    List<TicketItemEntity> findByTicketIdInOrderByTicketItemIdAsc(Collection<Long> ticketIds);

    List<TicketItemEntity> findByTicketIdOrderByTicketItemIdAsc(Long ticketId);
}
