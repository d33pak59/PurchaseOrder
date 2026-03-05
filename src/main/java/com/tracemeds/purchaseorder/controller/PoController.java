package com.tracemeds.purchaseorder.controller;
import com.tracemeds.purchaseorder.entity.PurchaseOrder;
import com.tracemeds.purchaseorder.repository.PurchaseOrderRepository;
import com.tracemeds.purchaseorder.service.S3Service;
import lombok.RequiredArgsConstructor;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/po")
@RequiredArgsConstructor
public class PoController {

    private final PurchaseOrderRepository purchaseOrderRepository;
    private final S3Service s3Service;

    //  Returns pre-signed S3 URL — share with frontend
    @GetMapping("/{poNumber}/download-url")
    public ResponseEntity<String> getDownloadUrl(@PathVariable String poNumber) {
        PurchaseOrder po = purchaseOrderRepository.findByPoNumber(poNumber)
                .orElseThrow(() -> new RuntimeException("PO not found"));

        String url = s3Service.generateDownloadUrl(po.getS3PdfKey());
        return ResponseEntity.ok(url);
    }

    // Streams PDF directly from API
    @GetMapping("/{poNumber}/download")
    public ResponseEntity<byte[]> downloadPdf(@PathVariable String poNumber) {
        PurchaseOrder po = purchaseOrderRepository.findByPoNumber(poNumber)
                .orElseThrow(() -> new RuntimeException("PO not found"));

        byte[] pdfBytes = s3Service.downloadPdf(po.getS3PdfKey());

        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"" + po.getPoNumber() + ".pdf\"")
                .body(pdfBytes);
    }
}