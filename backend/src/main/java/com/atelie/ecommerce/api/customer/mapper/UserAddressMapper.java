package com.atelie.ecommerce.api.customer.mapper;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;

import com.atelie.ecommerce.application.dto.customer.UserAddressRequest;
import com.atelie.ecommerce.application.dto.customer.UserAddressResponse;
import com.atelie.ecommerce.domain.customer.model.UserAddress;




@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface UserAddressMapper {

    @Mapping(target = "id", ignore = true)
    UserAddress toDomain(UserAddressRequest request);

    UserAddressResponse toResponse(UserAddress domain);
}
