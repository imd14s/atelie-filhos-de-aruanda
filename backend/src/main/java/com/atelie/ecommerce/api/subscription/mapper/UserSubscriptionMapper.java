package com.atelie.ecommerce.api.subscription.mapper;
import com.atelie.ecommerce.application.dto.subscription.UserSubscriptionItemResponse;
import com.atelie.ecommerce.application.dto.subscription.UserSubscriptionResponse;
import com.atelie.ecommerce.domain.subscription.model.Subscription;
import org.mapstruct.Mapper;
import org.mapstruct.ReportingPolicy;




/**
 * Mapper para conversão entre Domain Model de Assinatura e DTOs de Resposta (CP-1.5).
 * Cumpre a Clean Architecture: Isola a camada de API dos modelos de persistência.
 */
@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.IGNORE, builder = @org.mapstruct.Builder(disableBuilder = true))
public interface UserSubscriptionMapper {

	UserSubscriptionResponse toResponse(Subscription domain);

	UserSubscriptionItemResponse toItemResponse(Subscription.SubscriptionItem domain);
}
