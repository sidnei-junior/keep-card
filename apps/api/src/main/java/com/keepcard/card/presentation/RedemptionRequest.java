package com.keepcard.card.presentation;

import jakarta.validation.constraints.NotNull;
import java.util.UUID;

/**
 * Body of {@code POST /api/admin/redemptions}.
 *
 * @param customerId the customer, linked to an account
 * @param productId the reward product
 */
public record RedemptionRequest(
        @NotNull UUID customerId, @NotNull UUID productId) {}
