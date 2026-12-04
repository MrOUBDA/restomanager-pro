package com.restomanager.restaurant_service.dto;

import jakarta.validation.constraints.NotNull;

public record StockAdjustmentRequest(
    @NotNull Integer delta
) {}