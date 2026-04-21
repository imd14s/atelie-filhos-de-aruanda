package com.atelie.ecommerce.api.admin.mapper;
import com.atelie.ecommerce.application.dto.admin.AdminUserResponse;
import com.atelie.ecommerce.domain.auth.model.User;
import org.springframework.stereotype.Component;





@Component
public class AdminUserResponseMapper {

    public AdminUserResponse toResponse(User user) {
        if (user == null) return null;
        return new AdminUserResponse(
            user.getId(),
            user.getName(),
            user.getEmail(),
            user.getRole() != null ? user.getRole().name() : null,
            user.getActive() != null ? user.getActive() : false,
            user.getBirthDate(),
            user.getGender(),
            user.getCellphone(),
            user.getCreatedAt(),
            user.getUpdatedAt(),
            Boolean.TRUE.equals(user.getSubscribedNewsletter())
        );
    }
}
