package org.example.repository;

import org.example.entity.OrderEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface OrderRepository extends JpaRepository<OrderEntity, Long>, JpaSpecificationExecutor<OrderEntity> {

    @Query("SELECT o FROM OrderEntity o LEFT JOIN FETCH o.items WHERE o.orderId = ?1")
    Optional<OrderEntity> findByIdWithItems(Long orderId);

    @Query("SELECT DISTINCT o FROM OrderEntity o LEFT JOIN FETCH o.items WHERE o.orderId IN ?1")
    List<OrderEntity> findByOrderIdInWithItems(Collection<Long> orderIds);
}
