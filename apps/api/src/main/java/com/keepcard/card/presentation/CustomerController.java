package com.keepcard.card.presentation;

import com.keepcard.card.application.GetAccountCustomer;
import com.keepcard.card.domain.Customer;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** The logged-in customer's profile. */
@RestController
@RequestMapping("/api/customers")
public class CustomerController {

    private final GetAccountCustomer getAccountCustomer;

    /**
     * Creates the controller.
     *
     * @param getAccountCustomer the use case
     */
    public CustomerController(GetAccountCustomer getAccountCustomer) {
        this.getAccountCustomer = getAccountCustomer;
    }

    /**
     * Returns the customer of the bearer token's account. Answers 404 for a moment right after sign-up, while the
     * customer is still being created.
     *
     * @param jwt the authenticated token
     * @return the customer, or 404
     */
    @GetMapping("/me")
    public ResponseEntity<CustomerResponse> me(@AuthenticationPrincipal Jwt jwt) {
        return getAccountCustomer
                .handle(UUID.fromString(jwt.getSubject()))
                .map(CustomerResponse::from)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.status(HttpStatus.NOT_FOUND).build());
    }

    /**
     * Public view of a customer.
     *
     * @param id customer id
     * @param name customer name
     */
    public record CustomerResponse(UUID id, String name) {

        /**
         * Maps a domain customer.
         *
         * @param customer the customer
         * @return the response
         */
        public static CustomerResponse from(Customer customer) {
            return new CustomerResponse(customer.id(), customer.name());
        }
    }
}
