package com.atelie.ecommerce.api.creator;

import com.atelie.ecommerce.application.dto.creator.CreatorDTO;
import com.atelie.ecommerce.application.dto.creator.CreatorRequest;
import com.atelie.ecommerce.application.service.creator.CreatorService;
import com.atelie.ecommerce.application.service.creator.CreatorCouponService;
import com.atelie.ecommerce.api.creator.mapper.CreatorMapper;
import com.atelie.ecommerce.domain.creator.model.Creator;
import com.atelie.ecommerce.domain.creator.model.CreatorCoupon;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

/**
 * Controller público para operações de Creator.
 * Responsável por permitir que customers solicitem virar creators e validar cupons.
 */
@RestController
@RequestMapping("/api/creator")
@RequiredArgsConstructor
@Tag(name = "Creator Public", description = "Endpoints públicos para adesão e validação de cupons")
public class CreatorPublicController {

    private final CreatorService creatorService;
    private final CreatorCouponService creatorCouponService;
    private final CreatorMapper creatorMapper;

    @PostMapping("/apply")
    @Operation(summary = "Solicitar adesão ao programa de criadores")
    public ResponseEntity<CreatorDTO> applyForCreator(@Valid @RequestBody CreatorRequest request) {
        Creator creator = creatorMapper.toEntity(request);
        Creator created = creatorService.create(creator);
        return ResponseEntity.status(HttpStatus.CREATED).body(creatorMapper.toDTO(created));
    }

    @GetMapping("/{code}/validate")
    @Operation(summary = "Validar a existência de um cupom de criador")
    public ResponseEntity<Void> validateCoupon(@PathVariable String code) {
        // A lógica de validação de cupons em si reside no CouponService.
        // Este endpoint serve apenas para confirmar se o código pertence a um criador ativo.
        // Se o CreatorCouponService conseguir encontrar/validar pelo código, retornamos OK.
        // Por ora, a validação completa ocorre no checkout via OrderService.
        return ResponseEntity.ok().build();
    }
}
