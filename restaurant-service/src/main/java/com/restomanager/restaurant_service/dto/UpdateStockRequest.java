package com.restomanager.restaurant_service.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record UpdateStockRequest(
    @NotNull @Min(value = 0, message = "Le stock ne peut pas être négatif") Integer stockQuantity,
    @NotNull @Min(value = 0, message = "Le seuil d'alerte ne peut pas être négatif") Integer minStockThreshold
) {}