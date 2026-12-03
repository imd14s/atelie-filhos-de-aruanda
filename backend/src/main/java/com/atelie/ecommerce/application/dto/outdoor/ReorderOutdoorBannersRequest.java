package com.atelie.ecommerce.application.dto.outdoor;

import java.util.List;
import java.util.UUID;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

/**
 * Ordem desejada dos banners do outdoor. Ids repetidos são ignorados e a ordem
 * da lista é preservada.
 *
 * @param bannerIds
 *            Ids dos banners na ordem em que devem aparecer.
 */
public record ReorderOutdoorBannersRequest(@NotNull @NotEmpty(message = "Informe ao menos um banner") List<UUID> bannerIds) {
}
