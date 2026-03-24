package com.atelie.ecommerce.infrastructure.security;

import com.atelie.ecommerce.infrastructure.persistence.auth.entity.UserEntity;
import com.atelie.ecommerce.domain.auth.model.User;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.List;

public class UserPrincipal implements UserDetails {

    private final String id;
    private final String name;
    private final String email;
    private final String password;
    private final Collection<? extends GrantedAuthority> authorities;
    private final boolean active;
    private final String photoUrl;
    private final boolean subscribedNewsletter;
    private final String cellphone;
    private final String document;
    private final String documentType;
    private final java.time.LocalDate birthDate;
    private final String gender;

    public UserPrincipal(String id, String name, String email, String password, String photoUrl, boolean active,
            Collection<? extends GrantedAuthority> authorities, boolean subscribedNewsletter,
            String cellphone, String document, String documentType, java.time.LocalDate birthDate, String gender) {
        this.id = id;
        this.name = name;
        this.email = email;
        this.password = password;
        this.photoUrl = photoUrl;
        this.active = active;
        this.authorities = authorities;
        this.subscribedNewsletter = subscribedNewsletter;
        this.cellphone = cellphone;
        this.document = document;
        this.documentType = documentType;
        this.birthDate = birthDate;
        this.gender = gender;
    }

    public static UserPrincipal create(User user) {
        String roleName = user.getRole() == null ? "USER" : user.getRole().name().toUpperCase();
        if (!roleName.startsWith("ROLE_")) {
            roleName = "ROLE_" + roleName;
        }

        return new UserPrincipal(
                user.getId().toString(),
                user.getName(),
                user.getEmail(),
                user.getPassword(),
                user.getPhotoUrl(),
                Boolean.TRUE.equals(user.getActive()),
                List.of(new SimpleGrantedAuthority(roleName)),
                Boolean.TRUE.equals(user.getSubscribedNewsletter()),
                user.getCellphone(),
                user.getDocument(),
                user.getDocumentType(),
                user.getBirthDate(),
                user.getGender());
    }

    public static UserPrincipal create(UserEntity user) {
        String roleName = user.getRole() == null ? "USER" : user.getRole().toUpperCase();
        if (!roleName.startsWith("ROLE_")) {
            roleName = "ROLE_" + roleName;
        }

        return new UserPrincipal(
                user.getId().toString(),
                user.getName(),
                user.getEmail(),
                user.getPassword(),
                user.getPhotoUrl(),
                Boolean.TRUE.equals(user.getActive()),
                List.of(new SimpleGrantedAuthority(roleName)),
                Boolean.TRUE.equals(user.getSubscribedNewsletter()),
                user.getCellphone(),
                user.getDocument(),
                user.getDocumentType(),
                user.getBirthDate(),
                user.getGender());
    }

    public static UserPrincipal create(String id, String name, String email, String photoUrl,
            Collection<? extends GrantedAuthority> authorities, boolean subscribedNewsletter) {
        return new UserPrincipal(id, name, email, null, photoUrl, true, authorities, subscribedNewsletter, null, null, null, null, null);
    }

    public boolean isSubscribedNewsletter() {
        return subscribedNewsletter;
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getEmail() {
        return email;
    }

    public String getCellphone() {
        return cellphone;
    }

    public String getDocument() {
        return document;
    }

    public String getDocumentType() {
        return documentType;
    }

    public java.time.LocalDate getBirthDate() {
        return birthDate;
    }

    public String getGender() {
        return gender;
    }

    public String getPhotoUrl() {
        return photoUrl;
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return authorities;
    }

    @Override
    public String getPassword() {
        return password;
    }

    @Override
    public String getUsername() {
        return email;
    }

    @Override
    public boolean isAccountNonExpired() {
        return true;
    }

    @Override
    public boolean isAccountNonLocked() {
        return true;
    }

    @Override
    public boolean isCredentialsNonExpired() {
        return true;
    }

    @Override
    public boolean isEnabled() {
        return active;
    }
}
