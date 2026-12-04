package com.keepcard.card.presentation;

import jakarta.validation.constraints.NotNull;
import java.util.UUID;

/**
 * Body of {@code POST /api/admin/customers/{id}/link}.
 *
 * @param accountId the account the customer is linked to
 */
public record LinkCustomerRequest(@NotNull UUID accountId) {}
