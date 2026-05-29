package com.atelie.ecommerce.infrastructure.config;

import java.net.URI;

import lombok.extern.slf4j.Slf4j;

import jakarta.annotation.PostConstruct;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.BucketAlreadyExistsException;
import software.amazon.awssdk.services.s3.model.BucketAlreadyOwnedByYouException;
import software.amazon.awssdk.services.s3.model.CreateBucketRequest;

/**
 * Configuração do cliente S3 para armazenamento de mídia.
 * Cria o bucket automaticamente no startup se ele não existir (idempotente).
 * Ativado apenas quando app.storage.provider=s3.
 */
@Configuration
@Slf4j
@ConditionalOnProperty(name = "app.storage.provider", havingValue = "s3")
public class S3Config {

    @Value("${aws.s3.endpoint}")
    private String endpoint;

    @Value("${aws.s3.region}")
    private String region;

    @Value("${aws.access-key}")
    private String accessKey;

    @Value("${aws.secret-key}")
    private String secretKey;

    @Value("${aws.s3.bucket}")
    private String bucket;

    private S3Client s3Client;

    /**
     * Cria e retorna o bean S3Client configurado para MinIO com path-style access.
     * @return S3Client configurado com credenciais e endpoint do MinIO
     */
    @Bean
    public S3Client s3Client() {
        s3Client = S3Client.builder().endpointOverride(URI.create(endpoint)).region(Region.of(region))
                .credentialsProvider(StaticCredentialsProvider.create(AwsBasicCredentials.create(accessKey, secretKey)))
                .forcePathStyle(true)
                .build();
        return s3Client;
    }

    /**
     * Cria o bucket S3 no startup caso não exista.
     * Idempotente: BucketAlreadyOwnedByYouException e BucketAlreadyExistsException são ignoradas.
     */
    @PostConstruct
    public void ensureBucketExists() {
        if (s3Client == null) {
            return;
        }
        try {
            s3Client.createBucket(CreateBucketRequest.builder().bucket(bucket).build());
            log.info("[S3Config] Bucket '{}' criado com sucesso no endpoint '{}'", bucket, endpoint);
        } catch (BucketAlreadyOwnedByYouException exception) {
            log.info("[S3Config] Bucket '{}' já existe e pertence a esta conta (endpoint='{}')", bucket, endpoint);
        } catch (BucketAlreadyExistsException exception) {
            log.info("[S3Config] Bucket '{}' já existe (endpoint='{}')", bucket, endpoint);
        } catch (Exception exception) {
            log.warn("[S3Config] Falha ao criar bucket '{}' no endpoint '{}': {}", bucket, endpoint,
                    exception.getMessage());
        }
    }
}
