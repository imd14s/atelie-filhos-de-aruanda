package com.atelie.ecommerce.api.customer;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.atelie.ecommerce.api.customer.mapper.UserAddressMapper;
import com.atelie.ecommerce.application.dto.common.AddressRequest;
import com.atelie.ecommerce.application.dto.customer.UserAddressRequest;
import com.atelie.ecommerce.application.dto.customer.UserAddressResponse;
import com.atelie.ecommerce.application.security.UserPrincipal;
import com.atelie.ecommerce.application.service.customer.UserAddressService;
import com.atelie.ecommerce.domain.customer.model.UserAddress;





/**
 * Controller para gestão de endereços do usuário autenticado.
 * Todos os endpoints requerem autenticação via @PreAuthorize.
 */
@RestController
@RequestMapping("/api/addresses")
@PreAuthorize("isAuthenticated()")
public class UserAddressController {

    private final UserAddressService addressService;
    private final UserAddressMapper addressMapper;

    public UserAddressController(UserAddressService addressService, UserAddressMapper addressMapper) {
        this.addressService = addressService;
        this.addressMapper = addressMapper;
    }

    @GetMapping
    public ResponseEntity<List<UserAddressResponse>> getAddresses(@AuthenticationPrincipal UserPrincipal principal) {
        UUID userId = UUID.fromString(principal.getId());
        
        List<UserAddressResponse> responses = addressService.getUserAddresses(userId).stream()
                .map(addressMapper::toResponse)
                .collect(Collectors.toList());
                
        return ResponseEntity.ok(responses);
    }

    @PostMapping
    public ResponseEntity<UserAddressResponse> createAddress(
            @Valid @RequestBody UserAddressRequest request, @AuthenticationPrincipal UserPrincipal principal) {
        UUID userId = UUID.fromString(principal.getId());
        
        UserAddress address = addressMapper.toDomain(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(addressMapper.toResponse(addressService.createAddress(userId, address)));
    }

    @PutMapping("/{addressId}")
    public ResponseEntity<UserAddressResponse> updateAddress(@PathVariable UUID addressId,
            @Valid @RequestBody UserAddressRequest request, @AuthenticationPrincipal UserPrincipal principal) {
        UUID userId = UUID.fromString(principal.getId());
        
        UserAddress address = addressMapper.toDomain(request);
        return ResponseEntity.ok(addressMapper.toResponse(addressService.updateAddress(userId, addressId, address)));
    }

    @DeleteMapping("/{addressId}")
    public ResponseEntity<Void> deleteAddress(@PathVariable UUID addressId, @AuthenticationPrincipal UserPrincipal principal) {
        UUID userId = UUID.fromString(principal.getId());
        
        addressService.deleteAddress(userId, addressId);
        return ResponseEntity.noContent().build();
    }

    // Validation endpoint for address data without persisting
    @PostMapping("/validate")
    public ResponseEntity<Void> validateAddress(@Valid @RequestBody AddressRequest request) {
        // Bean Validation will automatically validate fields based on annotations.
        // If validation fails, GlobalExceptionHandler will translate to appropriate error response.
        return ResponseEntity.ok().build();
    }

}
