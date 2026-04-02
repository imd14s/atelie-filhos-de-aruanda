package com.atelie.ecommerce.api.customer;

import com.atelie.ecommerce.api.customer.dto.UserAddressRequest;
import com.atelie.ecommerce.api.customer.dto.UserAddressResponse;
import com.atelie.ecommerce.application.service.customer.UserAddressService;
import com.atelie.ecommerce.domain.customer.model.UserAddress;
import com.atelie.ecommerce.api.customer.mapper.UserAddressMapper;
import com.atelie.ecommerce.infrastructure.security.UserPrincipal;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/addresses")
public class UserAddressController {

    private final UserAddressService addressService;
    private final UserAddressMapper addressMapper;

    public UserAddressController(UserAddressService addressService, UserAddressMapper addressMapper) {
        this.addressService = addressService;
        this.addressMapper = addressMapper;
    }

    @GetMapping
    public ResponseEntity<List<UserAddressResponse>> getAddresses(Authentication authentication) {
        UUID userId = getAuthenticatedUserId(authentication);
        
        List<UserAddressResponse> responses = addressService.getUserAddresses(userId).stream()
                .map(addressMapper::toResponse)
                .collect(Collectors.toList());
                
        return ResponseEntity.ok(responses);
    }

    @PostMapping
    public ResponseEntity<UserAddressResponse> createAddress(
            @Valid @RequestBody UserAddressRequest request, Authentication authentication) {
        UUID userId = getAuthenticatedUserId(authentication);
        
        UserAddress address = addressMapper.toDomain(request);
        return ResponseEntity.ok(addressMapper.toResponse(addressService.createAddress(userId, address)));
    }

    @PutMapping("/{addressId}")
    public ResponseEntity<UserAddressResponse> updateAddress(@PathVariable UUID addressId,
            @Valid @RequestBody UserAddressRequest request, Authentication authentication) {
        UUID userId = getAuthenticatedUserId(authentication);
        
        UserAddress address = addressMapper.toDomain(request);
        return ResponseEntity.ok(addressMapper.toResponse(addressService.updateAddress(userId, addressId, address)));
    }

    @DeleteMapping("/{addressId}")
    public ResponseEntity<Void> deleteAddress(@PathVariable UUID addressId, Authentication authentication) {
        UUID userId = getAuthenticatedUserId(authentication);
        
        addressService.deleteAddress(userId, addressId);
        return ResponseEntity.noContent().build();
    }

    private UUID getAuthenticatedUserId(Authentication authentication) {
        if (authentication == null || !(authentication.getPrincipal() instanceof UserPrincipal)) {
            throw new AccessDeniedException("Autenticação necessária.");
        }
        UserPrincipal principal = (UserPrincipal) authentication.getPrincipal();
        return UUID.fromString(principal.getId());
    }

}
