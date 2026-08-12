package com.piyushmangave.inventoryservice.repositories;

import com.piyushmangave.inventoryservice.models.InventoryReservationLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface InventoryReservationLogRepository extends JpaRepository<InventoryReservationLog, Long> {
    Optional<InventoryReservationLog> findByOrderIdAndProductIdAndOperationType(Long orderId, Long productId, String operationType);
}
