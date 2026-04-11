package com.atelie.ecommerce.api.creator;

import com.atelie.ecommerce.application.dto.creator.CreatorDTO;
import com.atelie.ecommerce.application.dto.creator.CreatorRequest;
import com.atelie.ecommerce.application.service.creator.CreatorService;
import com.atelie.ecommerce.api.creator.mapper.CreatorMapper;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

/**
 * Controller público para operações de Creator.
 * Responsável por permitir que customers solicitem virar creators.
 */
@RestController
@RequestMapping("/api/creator")
@RequiredArgsConstructor
public class CreatorPublicController {

    private final CreatorService creatorService;
    private final CreatorMapper creatorMapper;

    /**
     * Permite que um customer solicite virar creator.
     * @param request dados da solicitação
     * @return creator criado (em status PENDING)
     */
    @PostMapping("/apply")
    public ResponseEntity<CreatorDTO> applyForCreator(@Valid @RequestBody CreatorRequest request) {
        // TODO: Implementar solicitação para virar creator
        return ResponseEntity.status(HttpStatus.CREATED).build();
    }

    /**
     * Valida cupom de creator.
     * @param code código do cupom
     * @return resposta de validação
     */
    @GetMapping("/{code}/validate")
    public ResponseEntity<Void> validateCoupon(@PathVariable String code) {
        // TODO: Implementar validação de cupom
        return ResponseEntity.ok().build();
    }
}
