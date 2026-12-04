package com.keepcard.card.presentation;

import com.keepcard.card.domain.Customer;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Size;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/**
 * Body of {@code POST /api/admin/cards}: either an existing customer's id or the name of a new anonymous customer.
 *
 * @param customerId existing owner, or {@code null}
 * @param customerName name of a new anonymous owner, or {@code null}
 */
public record IssueCardRequest(
        @Nullable UUID customerId,
        @Size(max = Customer.MAX_NAME_LENGTH) @Nullable String customerName) {

    /**
     * Checked by Bean Validation: exactly one of the two fields is filled.
     *
     * @return {@code true} when the owner is unambiguous
     */
    @AssertTrue(message = "Give either customerId or customerName")
    public boolean isExactlyOneOwner() {
        var hasName = customerName != null && !customerName.isBlank();
        return (customerId != null) != hasName;
    }
}
