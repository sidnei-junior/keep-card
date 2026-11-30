package com.keepcard.card.presentation;

import com.keepcard.card.application.SearchCustomers;
import com.keepcard.card.presentation.CardResponse.Owner;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Customer lookup for admins; {@code /api/admin/**} is restricted to the ADMIN role. */
@RestController
@RequestMapping("/api/admin/customers")
public class AdminCustomerController {

    private final SearchCustomers searchCustomers;

    /**
     * Creates the controller.
     *
     * @param searchCustomers search use case
     */
    public AdminCustomerController(SearchCustomers searchCustomers) {
        this.searchCustomers = searchCustomers;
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
}
