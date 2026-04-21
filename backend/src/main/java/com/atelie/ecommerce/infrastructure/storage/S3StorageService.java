package com.atelie.ecommerce.infrastructure.storage;

import com.atelie.ecommerce.domain.media.MediaStorageProvider;
import com.sksamuel.scrimage.ImmutableImage;
import com.sksamuel.scrimage.webp.WebpWriter;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;

import java.io.IOException;
import java.util.UUID;

@Service
@Slf4j
@RequiredArgsConstructor
@ConditionalOnProperty(name = "app.storage.provider", havingValue = "s3")
public class S3StorageService implements MediaStorageProvider {

    private final S3Client s3Client;

    @Value("${aws.s3.bucket}")
    private String bucket;

    @Value("${aws.s3.public-url}")
    private String publicUrl;

    @Override
    public String upload(MultipartFile file) {
        try {
            String originalName = file.getOriginalFilename();
            String contentType = file.getContentType();
            byte[] bytes = file.getBytes();

            if (isImage(contentType)) {
                return uploadOptimizedImage(bytes, originalName);
            }

            String filename = generateFilename(originalName);
            return uploadToS3(bytes, filename, contentType);
        } catch (IOException e) {
            log.error("Erro ao processar arquivo para upload S3", e);
            throw new RuntimeException("Falha no upload de mídia");
        }
    }

    @Override
    public String upload(byte[] bytes) {
        // Para bytes puros, assumimos imagem se possível ou binário
        try {
            return uploadOptimizedImage(bytes, "upload.bin");
        } catch (Exception e) {
            String filename = generateFilename("upload.bin");
            return uploadToS3(bytes, filename, "application/octet-stream");
        }
    }

    private String uploadOptimizedImage(byte[] bytes, String originalName) {
        try {
            // Pipeline de Otimização (M02)
            ImmutableImage image = ImmutableImage.loader().fromBytes(bytes);
            
            // 1. Redimensionar se maior que 1920px de largura
            if (image.width > 1920) {
                image = image.scaleToWidth(1920);
            }

            // 2. Converter para WebP com compressão de 75%
            byte[] optimizedBytes = image.bytes(WebpWriter.DEFAULT.withQ(75));
            
            String filename = generateFilename(originalName) + ".webp";
            return uploadToS3(optimizedBytes, filename, "image/webp");
        } catch (Exception e) {
            log.warn("Falha na otimização da imagem, enviando original: {}", e.getMessage());
            String filename = generateFilename(originalName);
            return uploadToS3(bytes, filename, "image/jpeg"); // Fallback
        }
    }

    private String uploadToS3(byte[] bytes, String filename, String contentType) {
        PutObjectRequest putObjectRequest = PutObjectRequest.builder()
                .bucket(bucket)
                .key(filename)
                .contentType(contentType)
                .build();

        s3Client.putObject(putObjectRequest, RequestBody.fromBytes(bytes));
        
        return String.format("%s/%s/%s", publicUrl, bucket, filename);
    }

    @Override
    public String deleteByPublicId(String publicId, String resourceType) {
        DeleteObjectRequest deleteObjectRequest = DeleteObjectRequest.builder()
                .bucket(bucket)
                .key(publicId)
                .build();

        s3Client.deleteObject(deleteObjectRequest);
        return "ok";
    }

    @Override
    public String deleteByPublicId(String publicId) {
        return deleteByPublicId(publicId, "image");
    }

    @Override
    public String extractPublicId(String url) {
        if (url == null || !url.contains(bucket)) return null;
        String[] parts = url.split(bucket + "/");
        return parts.length > 1 ? parts[1] : null;
    }

    @Override
    public String transformToWebP(String url) {
        return url;
    }

    private boolean isImage(String contentType) {
        return contentType != null && contentType.startsWith("image/");
    }

    private String generateFilename(String originalName) {
        String base = UUID.randomUUID().toString();
        if (originalName != null && originalName.contains(".")) {
            String ext = originalName.substring(originalName.lastIndexOf("."));
            // Se for imagem, a extensão será .webp após o processamento, então aqui pegamos apenas a base
            if (isImageByExtension(ext)) return base;
            return base + ext;
        }
        return base;
    }

    private boolean isImageByExtension(String ext) {
        String lower = ext.toLowerCase();
        return lower.equals(".jpg") || lower.equals(".jpeg") || lower.equals(".png") || lower.equals(".gif") || lower.equals(".webp");
    }
}
