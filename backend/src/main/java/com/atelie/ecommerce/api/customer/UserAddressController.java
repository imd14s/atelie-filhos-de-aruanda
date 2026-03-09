package com.atelie.ecommerce.api.customer;

import com.atelie.ecommerce.api.customer.dto.UserAddressRequest;
import com.atelie.ecommerce.api.customer.dto.UserAddressResponse;
import com.atelie.ecommerce.application.service.customer.UserAddressService;
import com.atelie.ecommerce.domain.customer.model.UserAddress;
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

    public UserAddressController(UserAddressService addressService) {
        this.addressService = addressService;
    }

    private void validateOwnership(UUID userId, Authentication authentication) {
        boolean isAdmin = authentication != null && authentication.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
        
        if (!isAdmin) {
            if (authentication == null) {
                throw new AccessDeniedException("Autenticação necessária.");
            }
            UserPrincipal principal = (UserPrincipal) authentication.getPrincipal();
            if (!userId.toString().equals(principal.getId())) {
                throw new AccessDeniedException("Você não tem permissão para esta ação.");
            }
        }
    }

    @GetMapping("/user/{userId}")
    public ResponseEntity<List<UserAddressResponse>> getAddresses(@PathVariable UUID userId, Authentication authentication) {
        validateOwnership(userId, authentication);
        
        List<UserAddressResponse> responses = addressService.getUserAddresses(userId).stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
                
        return ResponseEntity.ok(responses);
    }

    @PostMapping("/user/{userId}")
    public ResponseEntity<UserAddressResponse> createAddress(@PathVariable UUID userId,
            @Valid @RequestBody UserAddressRequest request, Authentication authentication) {
        validateOwnership(userId, authentication);
        
        UserAddress address = toDomain(request);
        return ResponseEntity.ok(toResponse(addressService.createAddress(userId, address)));
    }

    @PutMapping("/{addressId}/user/{userId}")
    public ResponseEntity<UserAddressResponse> updateAddress(@PathVariable UUID userId, @PathVariable UUID addressId,
            @Valid @RequestBody UserAddressRequest request, Authentication authentication) {
        validateOwnership(userId, authentication);
        
        UserAddress address = toDomain(request);
        return ResponseEntity.ok(toResponse(addressService.updateAddress(userId, addressId, address)));
    }

    @DeleteMapping("/{addressId}/user/{userId}")
    public ResponseEntity<Void> deleteAddress(@PathVariable UUID userId, @PathVariable UUID addressId, Authentication authentication) {
        validateOwnership(userId, authentication);
        
        addressService.deleteAddress(userId, addressId);
        return ResponseEntity.noContent().build();
    }

    private UserAddress toDomain(UserAddressRequest request) {
        return UserAddress.builder()
                .label(request.label())
                .street(request.street())
                .number(request.number())
                .complement(request.complement())
                .neighborhood(request.neighborhood())
                .city(request.city())
                .state(request.state())
                .zipCode(request.zipCode())
                .isDefault(request.isDefault())
                .build();
    }

    private UserAddressResponse toResponse(UserAddress domain) {
        return new UserAddressResponse(
                domain.getId(),
                domain.getLabel(),
                domain.getStreet(),
                domain.getNumber(),
                domain.getComplement(),
                domain.getNeighborhood(),
                domain.getCity(),
                domain.getState(),
                domain.getZipCode(),
                domain.getIsDefault()
        );
    }
}
