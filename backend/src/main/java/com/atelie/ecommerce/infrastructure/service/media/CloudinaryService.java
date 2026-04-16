package com.atelie.ecommerce.infrastructure.service.media;

import com.cloudinary.Cloudinary;
import com.cloudinary.utils.ObjectUtils;
import com.atelie.ecommerce.domain.exception.MediaStorageException;
import com.atelie.ecommerce.domain.media.MediaStorageProvider;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.Map;

/**
 * Cloudinary storage service for production environments.
 * 
 * Activated when app.storage.provider=cloudinary.
 * 
 * If CLOUDINARY_URL is not configured, operates in No-Op mode returning placeholder URLs.
 */
@Service
@Slf4j
@ConditionalOnProperty(name = "app.storage.provider", havingValue = "cloudinary")
public class CloudinaryService implements MediaStorageProvider {

    private final Cloudinary cloudinary;

    public CloudinaryService(@Value("${cloudinary.url:}") String cloudinaryUrl) {
        if (cloudinaryUrl != null && cloudinaryUrl.startsWith("cloudinary://")) {
            this.cloudinary = new Cloudinary(cloudinaryUrl);
        } else {
            log.warn("Cloudinary URL não configurada ou inválida. O serviço de upload operará em modo 'No-Op'.");
            this.cloudinary = null;
        }
    }

    public String upload(MultipartFile file) {
        if (cloudinary == null) {
            log.warn("Tentativa de upload ignorada: Cloudinary não configurado.");
            return "https://via.placeholder.com/150?text=Cloudinary+Not+Configured";
        }
        try {
            return upload(file.getBytes());
        } catch (IOException e) {
            throw new MediaStorageException("Falha ao ler bytes do arquivo", e);
        }
    }

    public String upload(byte[] bytes) {
        if (cloudinary == null) {
            log.warn("Tentativa de upload ignorada: Cloudinary não configurado.");
            return "https://via.placeholder.com/150?text=Cloudinary+Not+Configured";
    }
    try {
        Map uploadResult = cloudinary.uploader().upload(bytes, ObjectUtils.emptyMap());
        return (String) uploadResult.get("secure_url");
    } catch (IOException e) {
        log.error("Erro ao fazer upload para Cloudinary: {}", e.getMessage());
        throw new MediaStorageException("Falha ao fazer upload para Cloudinary", e);
    }
    }

    @Override
    public String deleteByPublicId(String publicId, String resourceType) {
        if (cloudinary == null) return "No-Op";
        try {
            Map result = cloudinary.uploader().destroy(publicId, ObjectUtils.asMap("resource_type", resourceType != null ? resourceType : "image"));
            return (String) result.get("result");
        } catch (IOException e) {
            log.error("Erro ao deletar recurso do Cloudinary publicId={}: {}", publicId, e.getMessage());
            return "error";
        }
    }

    @Override
    public String deleteByPublicId(String publicId) {
        return deleteByPublicId(publicId, "image");
    }

    @Override
    public String extractPublicId(String url) {
        // Exemplo:
        // https://res.cloudinary.com/dwkv9hnnk/image/upload/v12345/public_id.jpg
        String[] parts = url.split("/");
        String fileName = parts[parts.length - 1];
        return fileName.split("\\.")[0];
    }

    public String transformToWebP(String url) {
        if (url == null || !url.contains("res.cloudinary.com")) {
            return url;
        }

        String lowerUrl = url.toLowerCase();

        if (lowerUrl.contains("/video/")) {
            log.debug("Transformação WebP ignorada para vídeos: {}", url);
            return url;
        }

        if (lowerUrl.contains("f_webp")) {
            log.debug("URL já está em WebP: {}", url);
            return url;
        }

        int uploadIndex = lowerUrl.indexOf("/image/upload");
        if (uploadIndex == -1) {
            uploadIndex = lowerUrl.indexOf("/video/upload");
        }

        if (uploadIndex == -1) {
            log.warn("URL do Cloudinary não reconhecida para transformação: {}", url);
            return url;
        }

        String baseUrl = url.substring(0, uploadIndex + 14);
        String restOfUrl = url.substring(uploadIndex + 14);

        String transformedUrl = baseUrl + "/f_webp,q_80" + restOfUrl;

        log.debug("URL transformada para WebP: {} -> {}", url, transformedUrl);
        return transformedUrl;
    }
}
