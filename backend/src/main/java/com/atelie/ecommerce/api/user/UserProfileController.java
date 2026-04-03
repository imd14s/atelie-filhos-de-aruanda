package com.atelie.ecommerce.api.user;

import com.atelie.ecommerce.api.user.dto.ChangePasswordRequest;
import com.atelie.ecommerce.api.user.dto.UpdateProfileRequest;
import com.atelie.ecommerce.api.user.dto.UserProfileResponse;
import com.atelie.ecommerce.application.service.user.UserDeletionService;
import com.atelie.ecommerce.application.service.user.UserProfileService;
import com.atelie.ecommerce.domain.auth.UserRepository;
import com.atelie.ecommerce.domain.auth.model.User;
import com.atelie.ecommerce.application.security.UserPrincipal;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

import java.util.Map;
import java.util.UUID;

/**
 * Controller para gestão do perfil do usuário autenticado.
 * Todos os endpoints requerem autenticação via @PreAuthorize.
 */
@RestController
@RequestMapping("/api/users/profile")
@RequiredArgsConstructor
@PreAuthorize("isAuthenticated()")
public class UserProfileController {

    private final UserRepository userRepository;
    private final UserProfileService userProfileService;
    private final UserDeletionService userDeletionService;

    /**
     * Retorna o perfil completo do usuário autenticado.
     * @param principal O principal do usuário autenticado (injetado pelo Spring Security).
     * @return DTO com os dados do perfil do usuário.
     */
    @GetMapping
    public ResponseEntity<UserProfileResponse> getProfile(@AuthenticationPrincipal UserPrincipal principal) {
        User user = userRepository.findById(UUID.fromString(principal.getId()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Usuário não encontrado"));

        return ResponseEntity.ok(UserProfileResponse.builder()
                .id(user.getId())
                .name(user.getName())
                .email(user.getEmail())
                .role(user.getRole() != null ? user.getRole().name() : null)
                .photoUrl(user.getPhotoUrl())
                .googleId(user.getGoogleId())
                .emailVerified(user.getEmailVerified())
                .cellphone(user.getCellphone())
                .birthDate(user.getBirthDate())
                .gender(user.getGender())
                .build());
    }

    /**
     * Atualiza parcialmente o perfil do usuário autenticado.
     * @param principal O principal do usuário autenticado.
     * @param request Dados parciais para atualização do perfil.
     * @return 200 OK se a atualização foi bem sucedida.
     */
    @PatchMapping
    public ResponseEntity<Void> updateProfile(@AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody UpdateProfileRequest request) {
        userProfileService.updateProfile(UUID.fromString(principal.getId()), request);
        return ResponseEntity.ok().build();
    }

    /**
     * Atualiza a foto de perfil do usuário autenticado.
     * Deleta a foto anterior do storage se houver troca.
     * @param principal O principal do usuário autenticado.
     * @param payload Map contendo a chave 'photoUrl' com a nova URL da foto.
     * @return 200 OK se a atualização foi bem sucedida.
     */
    @PatchMapping("/photo")
    public ResponseEntity<Void> updatePhoto(@AuthenticationPrincipal UserPrincipal principal,
            @RequestBody Map<String, String> payload) {
        String photoUrl = payload.get("photoUrl");
        userProfileService.updatePhoto(UUID.fromString(principal.getId()), photoUrl);
        return ResponseEntity.ok().build();
    }

    /**
     * Altera a senha do usuário autenticado.
     * @param principal O principal do usuário autenticado.
     * @param request DTO com senha atual e nova senha.
     * @return 200 OK se a senha foi alterada com sucesso.
     */
    @PostMapping("/password")
    public ResponseEntity<Void> changePassword(@AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody ChangePasswordRequest request) {
        userProfileService.changePassword(UUID.fromString(principal.getId()), request);
        return ResponseEntity.ok().build();
    }

    /**
     * Exclui permanentemente a conta do usuário autenticado.
     * @param principal O principal do usuário autenticado.
     * @return 204 No Content se a exclusão foi bem sucedida.
     */
    @DeleteMapping
    public ResponseEntity<Void> deleteProfile(@AuthenticationPrincipal UserPrincipal principal) {
        userDeletionService.deleteUser(UUID.fromString(principal.getId()));
        return ResponseEntity.noContent().build();
    }
}
