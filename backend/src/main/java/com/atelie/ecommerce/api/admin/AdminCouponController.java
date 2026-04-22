package com.atelie.ecommerce.api.admin;

import java.util.UUID;

import lombok.RequiredArgsConstructor;

import jakarta.validation.Valid;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.atelie.ecommerce.api.marketing.mapper.CouponMapper;
import com.atelie.ecommerce.application.dto.marketing.CouponRequestDTO;
import com.atelie.ecommerce.application.dto.marketing.CouponResponseDTO;
import com.atelie.ecommerce.application.dto.marketing.CouponStatusRequest;
import com.atelie.ecommerce.application.service.marketing.CouponService;
import com.atelie.ecommerce.domain.marketing.model.Coupon;

/** Controller administrativo para gestão de cupons. */
@RestController
@RequestMapping("/api/admin/marketing/coupons")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class AdminCouponController {

	private final CouponService couponService;
	private final CouponMapper couponMapper;

	@GetMapping
	public ResponseEntity<Page<CouponResponseDTO>> getAll(
			@PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
		return ResponseEntity.ok(couponService.getAll(pageable).map(couponMapper::toResponse));
	}

	@PostMapping
	public ResponseEntity<CouponResponseDTO> create(@Valid @RequestBody CouponRequestDTO request) {
		Coupon coupon = couponMapper.toEntity(request);
		return ResponseEntity.status(HttpStatus.CREATED).body(couponMapper.toResponse(couponService.create(coupon)));
	}

	@GetMapping("/{entityId}")
	public ResponseEntity<CouponResponseDTO> getById(@PathVariable UUID entityId) {
		return couponService.findById(entityId).map(coupon -> ResponseEntity.ok(couponMapper.toResponse(coupon))).orElseThrow(
				() -> new com.atelie.ecommerce.domain.exception.NotFoundException("Cupom não encontrado."));
	}

	@PutMapping("/{entityId}")
	public ResponseEntity<CouponResponseDTO> update(@PathVariable UUID entityId,
			@Valid @RequestBody CouponRequestDTO request) {
		Coupon details = couponMapper.toEntity(request);
		return ResponseEntity.ok(couponMapper.toResponse(couponService.update(entityId, details)));
	}

	@PatchMapping("/{entityId}/status")
	public ResponseEntity<CouponResponseDTO> updateStatus(@PathVariable UUID entityId,
			@Valid @RequestBody CouponStatusRequest request) {
		return ResponseEntity.ok(couponMapper.toResponse(couponService.updateStatus(entityId, request.getActive())));
	}

	@DeleteMapping("/{entityId}")
	public ResponseEntity<Void> delete(@PathVariable UUID entityId) {
		couponService.delete(entityId);
		return ResponseEntity.noContent().build();
	}
}
