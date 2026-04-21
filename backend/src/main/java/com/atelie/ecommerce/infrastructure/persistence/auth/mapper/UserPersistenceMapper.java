package com.atelie.ecommerce.infrastructure.persistence.auth.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;

import com.atelie.ecommerce.domain.auth.model.User;
import com.atelie.ecommerce.domain.auth.model.Role;
import com.atelie.ecommerce.infrastructure.persistence.auth.entity.UserEntity;

@Mapper(componentModel = "spring")
public interface UserPersistenceMapper {

    @Mapping(target = "role", source = "role", qualifiedByName = "stringToRole")
    @Mapping(target = "verificationCodeAttempts", source = "verificationCodeAttempts")
    @Mapping(target = "verificationCodeLockedUntil", source = "verificationCodeLockedUntil")
    @Mapping(target = "loginAttempts", source = "loginAttempts")
    @Mapping(target = "loginLockedUntil", source = "loginLockedUntil")
    User toDomain(UserEntity entity);

    @Mapping(target = "role", source = "role", qualifiedByName = "roleToString")
    @Mapping(target = "verificationCodeAttempts", source = "verificationCodeAttempts")
    @Mapping(target = "verificationCodeLockedUntil", source = "verificationCodeLockedUntil")
    @Mapping(target = "loginAttempts", source = "loginAttempts")
    @Mapping(target = "loginLockedUntil", source = "loginLockedUntil")
    UserEntity toEntity(User domain);

    @Named("stringToRole")
    default Role stringToRole(String role) {
        if (role == null) return null;
        try {
            return Role.valueOf(role);
        } catch (IllegalArgumentException e) {
            return Role.CUSTOMER;
        }
    }

    @Named("roleToString")
    default String roleToString(Role role) {
        if (role == null) return null;
        return role.name();
    }
}
