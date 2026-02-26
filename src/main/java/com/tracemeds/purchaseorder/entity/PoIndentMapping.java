package com.tracemeds.purchaseorder.entity;
import jakarta.persistence.*;
import lombok.*;
import java.util.UUID;

    @Entity
    @Data
    @Builder
    @AllArgsConstructor
    @NoArgsConstructor
    @Table(name = "po_indent_mapping")
    public class PoIndentMapping {
        @Id
        @GeneratedValue(strategy = GenerationType.UUID)
        private UUID id;

        private String indentNumber;

        @ManyToOne
        @JoinColumn(name = "po_id")
        private PurchaseOrder purchaseOrder;
    }

