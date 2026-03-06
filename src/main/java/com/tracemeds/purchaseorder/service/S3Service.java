package com.tracemeds.purchaseorder.service;
import io.github.cdimascio.dotenv.Dotenv;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.*;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;
import software.amazon.awssdk.services.s3.presigner.model.GetObjectPresignRequest;

import java.time.Duration;

@Service
@RequiredArgsConstructor
@Slf4j
public class S3Service {

    private final S3Client s3Client;
    private final S3Presigner s3Presigner;
    Dotenv dotenv = Dotenv.load();

    private final String bucketName=dotenv.get("S3_BUCKET_NAME");

    //  Upload PDF → S3
    public String uploadPdf(String poNumber, byte[] pdfBytes) {
        String s3Key = "purchase-orders/" + poNumber + ".pdf";

        s3Client.putObject(
                PutObjectRequest.builder()
                        .bucket(bucketName)
                        .key(s3Key)
                        .contentType("application/pdf")
                        .build(),
                RequestBody.fromBytes(pdfBytes)
        );

        log.info(" PDF uploaded to S3: s3://{}/{}", bucketName, s3Key);
        return s3Key;
    }

    //  Pre-signed download URL (valid 15 min)
    public String generateDownloadUrl(String s3Key) {
        return s3Presigner.presignGetObject(
                GetObjectPresignRequest.builder()
                        .signatureDuration(Duration.ofMinutes(15))
                        .getObjectRequest(r -> r.bucket(bucketName).key(s3Key))
                        .build()
        ).url().toString();
    }

    //  Direct byte download
    public byte[] downloadPdf(String s3Key) {
        return s3Client.getObjectAsBytes(
                GetObjectRequest.builder()
                        .bucket(bucketName)
                        .key(s3Key)
                        .build()
        ).asByteArray();
    }
}