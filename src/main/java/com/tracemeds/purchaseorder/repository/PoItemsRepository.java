package com.tracemeds.purchaseorder.repository;

import com.tracemeds.purchaseorder.entity.PoItems;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface PoItemsRepository extends JpaRepository<PoItems, UUID> {
}
