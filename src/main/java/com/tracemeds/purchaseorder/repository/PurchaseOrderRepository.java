package com.tracemeds.purchaseorder.repository;
import com.tracemeds.purchaseorder.entity.PurchaseOrder;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.Optional;
import java.util.UUID;

public interface PurchaseOrderRepository extends JpaRepository<PurchaseOrder, UUID> {

    @Query(value = "SELECT nextval('po_seq')", nativeQuery = true)
    Long getNextSequenceValue();

    Optional<PurchaseOrder> findByPoNumber(String poNumber);
}
