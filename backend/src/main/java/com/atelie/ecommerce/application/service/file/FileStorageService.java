package com.atelie.ecommerce.application.service.file;

import java.io.IOException;

import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import com.atelie.ecommerce.domain.exception.MediaStorageException;
import com.atelie.ecommerce.domain.media.MediaGateway;

/**
 * @deprecated Use MediaGateway instead.
 * Adapter mantido para compatibilidade.
 */
@Deprecated
@Service
public class FileStorageService {

    private final MediaGateway mediaGateway;

    public FileStorageService(MediaGateway mediaGateway) {
        this.mediaGateway = mediaGateway;
    }

    public String saveFile(MultipartFile file) {
        try {
            var asset = mediaGateway.upload(file.getBytes(), file.getOriginalFilename(), file.getContentType(), true);
            return "/api/media/public/" + asset.getId();
        } catch (IOException e) {
            throw new MediaStorageException("Falha ao ler bytes do arquivo", e);
        }
    }
}
