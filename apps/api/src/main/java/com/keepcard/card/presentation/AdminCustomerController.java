package com.keepcard.card.presentation;

import com.keepcard.card.application.LinkCustomer;
import com.keepcard.card.application.SearchCustomers;
import com.keepcard.card.presentation.CardResponse.Owner;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Customer lookup and linking for admins; {@code /api/admin/**} is restricted to the ADMIN role. */
@RestController
@RequestMapping("/api/admin/customers")
public class AdminCustomerController {

    private final SearchCustomers searchCustomers;
    private final LinkCustomer linkCustomer;

    /**
     * Creates the controller.
     *
     * @param searchCustomers search use case
     * @param linkCustomer link use case
     */
    public AdminCustomerController(SearchCustomers searchCustomers, LinkCustomer linkCustomer) {
        this.searchCustomers = searchCustomers;
        this.linkCustomer = linkCustomer;
    }

    /**
     * Searches customers by name, anonymous or with an account.
     *
     * @param query part of the name
     * @return up to 20 customers in alphabetical order
     */
    @GetMapping
    public List<Owner> search(@RequestParam(defaultValue = "") String query) {
        return searchCustomers.handle(query).stream().map(Owner::from).toList();
    }

    /**
     * Links an anonymous customer to an account; the link is final.
     *
     * @param id the anonymous customer
     * @param request the account
     * @return the linked customer
     */
    @PostMapping("/{id}/link")
    public Owner link(@PathVariable UUID id, @Valid @RequestBody LinkCustomerRequest request) {
        return Owner.from(linkCustomer.handle(id, request.accountId()));
    }
}
