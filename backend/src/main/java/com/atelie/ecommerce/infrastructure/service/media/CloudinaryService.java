package com.atelie.ecommerce.infrastructure.service.media;

import com.cloudinary.Cloudinary;
import com.cloudinary.utils.ObjectUtils;
import com.atelie.ecommerce.domain.exception.MediaStorageException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.Map;

@Service
@Slf4j
public class CloudinaryService {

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
            Map uploadResult = cloudinary.uploader().upload(bytes, ObjectUtils.asMap(
                    "resource_type", "auto",
                    "quality", "auto",
                    "fetch_format", "auto"));
            return (String) uploadResult.get("secure_url");
        } catch (IOException e) {
            log.error("Erro fatal no upload Cloudinary: {}", e.getMessage(), e);
            throw new MediaStorageException("Falha ao fazer upload para o Cloudinary", e);
        }
    }


    public String delete(String publicId, String resourceType) {
        if (cloudinary == null) return "No-Op";
        try {
            Map result = cloudinary.uploader().destroy(publicId, ObjectUtils.asMap("resource_type", resourceType != null ? resourceType : "image"));
            return (String) result.get("result");
        } catch (IOException e) {
            log.error("Erro ao deletar recurso do Cloudinary publicId={}: {}", publicId, e.getMessage());
            return "error";
        }
    }

    public String delete(String publicId) {
        return delete(publicId, "image");
    }

    public String extractPublicId(String url) {
        // Exemplo:
        // https://res.cloudinary.com/dwkv9hnnk/image/upload/v12345/public_id.jpg
        String[] parts = url.split("/");
        String fileName = parts[parts.length - 1];
        return fileName.split("\\.")[0];
    }
}
