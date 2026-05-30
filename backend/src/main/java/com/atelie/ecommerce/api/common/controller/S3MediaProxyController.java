package com.atelie.ecommerce.api.common.controller;

import java.util.concurrent.TimeUnit;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import software.amazon.awssdk.core.ResponseInputStream;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectResponse;
import software.amazon.awssdk.services.s3.model.NoSuchKeyException;

@RestController
@RequestMapping("/api/s3-media")
@ConditionalOnProperty(name = "app.storage.provider", havingValue = "s3")
public class S3MediaProxyController {

    private static final Logger log = LoggerFactory.getLogger(S3MediaProxyController.class);
    private static final CacheControl CACHE_CONTROL = CacheControl.maxAge(30, TimeUnit.DAYS).cachePublic();

    private final S3Client s3Client;

    @Value("${aws.s3.bucket}")
    private String bucket;

    public S3MediaProxyController(S3Client s3Client) {
        this.s3Client = s3Client;
    }

    @GetMapping("/{bucketName}/{objectKey:.+}")
    public ResponseEntity<byte[]> proxyWithBucket(
            @PathVariable String bucketName,
            @PathVariable String objectKey) {
        if (!bucketName.equals(bucket)) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).build();
        }
        return proxyFile(objectKey);
    }

    @GetMapping("/{objectKey:.+}")
    public ResponseEntity<byte[]> proxyDirect(@PathVariable String objectKey) {
        return proxyFile(objectKey);
    }

    private ResponseEntity<byte[]> proxyFile(String objectKey) {
        try {
            GetObjectRequest getObjectRequest = GetObjectRequest.builder()
                    .bucket(bucket)
                    .key(objectKey)
                    .build();

            ResponseInputStream<GetObjectResponse> responseInputStream = s3Client.getObject(getObjectRequest);
            byte[] bytes = responseInputStream.readAllBytes();

            String contentType = responseInputStream.response().contentType();
            if (contentType == null || contentType.isBlank()) {
                contentType = guessContentType(objectKey);
            }

            return ResponseEntity.ok()
                    .contentType(MediaType.parseMediaType(contentType))
                    .cacheControl(CACHE_CONTROL)
                    .body(bytes);
        } catch (NoSuchKeyException exception) {
            log.warn("S3 object not found: bucket={}, objectKey={}", bucket, objectKey);
            return ResponseEntity.status(HttpStatus.NOT_FOUND).build();
        } catch (Exception exception) {
            log.error("Error proxying S3 object: bucket={}, objectKey={}", bucket, objectKey, exception);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    private String guessContentType(String objectKey) {
        if (objectKey == null) return MediaType.APPLICATION_OCTET_STREAM_VALUE;
        String lowerKey = objectKey.toLowerCase();
        if (lowerKey.endsWith(".webp")) return "image/webp";
        if (lowerKey.endsWith(".jpg") || lowerKey.endsWith(".jpeg")) return "image/jpeg";
        if (lowerKey.endsWith(".png")) return "image/png";
        if (lowerKey.endsWith(".gif")) return "image/gif";
        if (lowerKey.endsWith(".mp4")) return "video/mp4";
        if (lowerKey.endsWith(".webm")) return "video/webm";
        return MediaType.APPLICATION_OCTET_STREAM_VALUE;
    }
}
