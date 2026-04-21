package com.atelie.ecommerce.api.media;
import com.atelie.ecommerce.application.dto.media.MediaResponse;
import com.atelie.ecommerce.application.service.media.MediaApplicationService;
import com.atelie.ecommerce.domain.media.model.MediaAsset;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.net.URI;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;





/**
 * Controller para Gestão de Mídia.
 * Segue RESTful e Clean Architecture: Depende da camada ApplicationService
 * e não possui lógica de infraestrutura ou acoplamento com persistência.
 */
@RestController
@RequestMapping("/api/media")
@RequiredArgsConstructor
@Tag(name = "Mídia", description = "Upload e recuperação de arquivos de mídia")
public class MediaController {

    private final MediaApplicationService mediaService;

    /**
     * Endpoint RESTful para upload de mídia.
     * Alterado de /upload para a raiz do recurso POST /api/media (RFC 7807).
     */
    @PostMapping
    @Operation(summary = "Realiza o upload de uma mídia")
    public ResponseEntity<MediaResponse> upload(
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "category", required = false) String category,
            @RequestParam(value = "public", defaultValue = "false") boolean isPublic) {
        
        MediaAsset saved = mediaService.upload(file, category, isPublic);
        
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(new MediaResponse(
                        String.valueOf(saved.getId()), 
                        saved.getStorageKey(), 
                        saved.getType(),
                        saved.getOriginalFilename()
                ));
    }

    /**
     * Recupera e redireciona para a URL pública da mídia.
     */
    @GetMapping("/public/{filename:.+}")
    @Operation(summary = "Redireciona para a URL pública da mídia")
    public ResponseEntity<Void> downloadPublic(@PathVariable("filename") String filename) {
        long id;
        try {
            String idStr = filename;
            if (idStr.contains(".")) {
                idStr = idStr.substring(0, idStr.lastIndexOf("."));
            }
            id = Long.parseLong(idStr);
        } catch (NumberFormatException e) {
            return ResponseEntity.notFound().build();
        }

        return mediaService.getUrl(id)
                .map(url -> ResponseEntity.status(HttpStatus.FOUND)
                        .location(URI.create(url))
                        .<Void>build())
                .orElse(ResponseEntity.notFound().build());
    }
}
