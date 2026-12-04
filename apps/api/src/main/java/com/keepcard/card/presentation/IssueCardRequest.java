package com.keepcard.card.presentation;

import com.keepcard.card.domain.Customer;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/**
 * Body of {@code POST /api/admin/cards}: either an existing customer's id or the name of a new anonymous customer.
 *
 * @param customerId existing owner, or {@code null}
 * @param customerName name of a new anonymous owner, or {@code null}
 * @param customerPhone optional phone of the new anonymous owner, any format with 10 to 13 digits
 */
public record IssueCardRequest(
        @Nullable UUID customerId,
        @Size(max = Customer.MAX_NAME_LENGTH) @Nullable String customerName,

        @Pattern(regexp = Customer.PHONE_INPUT_PATTERN) @Nullable
        String customerPhone) {

    /**
     * Checked by Bean Validation: exactly one of the two fields is filled.
     *
     * @return {@code true} when the owner is unambiguous
     */
    @AssertTrue(message = "Give either customerId or customerName")
    public boolean isExactlyOneOwner() {
        return (customerId != null) != hasName();
    }

    /**
     * Checked by Bean Validation: a phone only describes a new customer.
     *
     * @return {@code true} unless a phone comes with an existing customer's id
     */
    @AssertTrue(message = "customerPhone is only accepted with customerName")
    public boolean isPhoneForNewCustomer() {
        return customerPhone == null || customerPhone.isBlank() || hasName();
    }

    private boolean hasName() {
        return customerName != null && !customerName.isBlank();
    }
}
