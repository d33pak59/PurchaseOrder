package com.tracemeds.purchaseorder.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.tracemeds.purchaseorder.dto.IndentItemsDto;
import com.tracemeds.purchaseorder.dto.IndentResponse;
import com.tracemeds.purchaseorder.entity.*;
import com.tracemeds.purchaseorder.repository.PurchaseOrderRepository;
import io.github.cdimascio.dotenv.Dotenv;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import software.amazon.awssdk.services.sqs.SqsClient;
import software.amazon.awssdk.services.sqs.model.*;

import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class PoGenerationService {

    private final PoPdfService poPdfService;
    private final S3Service s3Service;
    private final SqsClient sqsClient;
    private final PurchaseOrderRepository purchaseOrderRepository;
    private final ObjectMapper objectMapper;
    Dotenv dotenv = Dotenv.load();
    private final String queueUrl=dotenv.get("SQS_QUEUE_URL");


    //   Poll SQS using Scheduler for Set as per your preference to reduce cost;

    @Scheduled(fixedDelay = 300000) // 5 min for testing purpose
    public void pollAndGeneratePO() {
        log.info(" Polling SQS for Approved Indents...");

        ReceiveMessageRequest receiveRequest = ReceiveMessageRequest.builder()
                .queueUrl(queueUrl)
                .maxNumberOfMessages(10)   // fetch up to 10 at a time
                .waitTimeSeconds(10)        // long polling ho rha hai to reduce cost
                .build();

        List<Message> messages = sqsClient.receiveMessage(receiveRequest).messages();

        if (messages.isEmpty()) {
            log.info(" No messages in SQS.");
            return;
        }


        //   Deserialize all messages(from message type to IndentResponse type)

        List<IndentResponse> indentList = new ArrayList<>();
        Map<String, String> indentToReceiptHandle = new HashMap<>(); // to delete after processing

        for (Message message : messages) {
            try {
                IndentResponse indent = objectMapper.readValue(message.body(), IndentResponse.class);
                indentList.add(indent);
                indentToReceiptHandle.put(indent.getIndentNumber(), message.receiptHandle());
                log.info(" Received Indent from SQS: {}", indent.getIndentNumber());
            } catch (Exception e) {
                log.error(" Failed to deserialize message: {}", e.getMessage());
            }
        }


        //   Aggregate + Generate PO
        // (here I will using Drug Name for aggregation it will change once drugId will be passed)

        PurchaseOrder po = aggregateAndBuildPO(indentList);

    // Save PO to database to get Po Number
        purchaseOrderRepository.save(po);
        log.info(" PO saved to DB: {}", po.getPoNumber());

        // Generate PDF from saved PO
        byte[] pdfBytes = poPdfService.generatePoPdf(po);

        // Upload PDF to S3
        String s3Key = s3Service.uploadPdf(po.getPoNumber(), pdfBytes);

        // Save S3 key back in PO
        po.setS3PdfKey(s3Key);
        purchaseOrderRepository.save(po);

        log.info(" PDF uploaded and S3 key saved for PO: {}", po.getPoNumber());
        purchaseOrderRepository.save(po);
        log.info(" PO saved to DB: {}", po.getPoNumber());


        //  STEP 4: Delete processed messages

        indentToReceiptHandle.values().forEach(this::deleteMessage);
    }

    //  Aggregation Logic
    // Groups all indent items by drugName
    // Sums up quantities for same drug

    private PurchaseOrder aggregateAndBuildPO(List<IndentResponse> indentList) {

        // Group items by drugName and sum quantities
        Map<String, Integer> aggregatedItems = new HashMap<>();

        for (IndentResponse indent : indentList) {
            for (IndentItemsDto item : indent.getItems()) {
                aggregatedItems.merge(
                        item.getDrugName(),
                        item.getQuantity(),
                        Integer::sum   // if same drug exists then  sum quantities
                );
            }
        }

        // Total quantity across all drugs
        int totalQty = aggregatedItems.values().stream().mapToInt(Integer::intValue).sum();

        // Custom PO_Number generation same login as indent Number.

        Long nextVal = purchaseOrderRepository.getNextSequenceValue();
        String poNumber = "PO-2026-" + String.format("%03d", nextVal);

        // Build PO entity
        PurchaseOrder po = PurchaseOrder.builder()
                .poNumber(poNumber)
                .status(PoStatus.CREATED)
                .totalQuantity(totalQty)
                .items(new ArrayList<>())
                .indentMappings(new ArrayList<>())
                .build();

        // master drug ko fetch kr ke yaha se hm unit price bhi add kr skte hai.
        // Build PoItems from aggregated map
        List<PoItems> poItems = aggregatedItems.entrySet().stream()
                .map(entry -> PoItems.builder()
                        .itemName(entry.getKey())       // drugName
                        .totalQuantity(entry.getValue()) // summed quantity
                        .purchaseOrder(po)
                        .build()
                )
                .collect(Collectors.toList());

        po.setItems(poItems);


        // Build PoIndentMapping — track which indents are part of this PO
        List<PoIndentMapping> mappings = indentList.stream()
                .map(indent -> PoIndentMapping.builder()
                        .indentNumber(indent.getIndentNumber())
                        .purchaseOrder(po)
                        .build()
                )
                .collect(Collectors.toList());

        po.setIndentMappings(mappings);

        log.info(" PO Built: {} | Total Qty: {} | Drugs: {}",
                poNumber, totalQty, aggregatedItems.keySet());

        return po;
    }

    // =========================================
    //  Delete message from SQS
    // =========================================
    private void deleteMessage(String receiptHandle) {
        DeleteMessageRequest deleteRequest = DeleteMessageRequest.builder()
                .queueUrl(queueUrl)
                .receiptHandle(receiptHandle)
                .build();
        sqsClient.deleteMessage(deleteRequest);
        log.info(" SQS Message Deleted");
    }
}