package com.atelie.ecommerce.domain.common.event;

import org.springframework.context.ApplicationEvent;

import java.util.UUID;

public class UserAddressChangedEvent extends ApplicationEvent {

    private final UUID userId;
    private final UUID addressId;
    private final String cep;

    public UserAddressChangedEvent(Object source, UUID userId, UUID addressId, String cep) {
        super(source);
        this.userId = userId;
        this.addressId = addressId;
        this.cep = cep;
    }

    public UUID getUserId() {
        return userId;
    }

    public UUID getAddressId() {
        return addressId;
    }

    public String getCep() {
        return cep;
    }
}