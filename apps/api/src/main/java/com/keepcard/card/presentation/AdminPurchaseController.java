package com.keepcard.card.presentation;

import com.keepcard.card.application.ChangePurchase;
import com.keepcard.card.application.CheckPayment;
import com.keepcard.card.application.ListPurchases;
import com.keepcard.card.application.RegisterPurchase;
import com.keepcard.card.domain.Purchase.Payment;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import org.jspecify.annotations.Nullable;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Purchase registration for admins; {@code /api/admin/**} is restricted to the ADMIN role. */
@RestController
@RequestMapping("/api/admin/purchases")
public class AdminPurchaseController {

    private final RegisterPurchase registerPurchase;
    private final ListPurchases listPurchases;
    private final ChangePurchase changePurchase;
    private final CheckPayment checkPayment;

    /**
     * Creates the controller.
     *
     * @param registerPurchase register use case
     * @param listPurchases list use case
     * @param changePurchase edit and cancel use case
     * @param checkPayment payment check use case
     */
    public AdminPurchaseController(
            RegisterPurchase registerPurchase,
            ListPurchases listPurchases,
            ChangePurchase changePurchase,
            CheckPayment checkPayment) {
        this.registerPurchase = registerPurchase;
        this.listPurchases = listPurchases;
        this.changePurchase = changePurchase;
        this.checkPayment = checkPayment;
    }

    /**
     * Lists purchases, newest first.
     *
     * @param customerId one customer's purchases, or none for the latest 50 of the store
     * @param payment {@code UNCHECKED} for every active purchase still unchecked, however old, or {@code PAID} for the
     *     active paid ones; none lists every purchase, cancelled ones included
     * @return the purchases
     */
    @GetMapping
    public List<PurchaseResponse> list(
            @RequestParam(required = false) @Nullable UUID customerId,
            @RequestParam(required = false) @Nullable Payment payment) {
        return listPurchases.handle(customerId, payment).stream()
                .map(PurchaseResponse::from)
                .toList();
    }

    /**
     * Returns one purchase.
     *
     * @param id purchase id
     * @return the purchase
     */
    @GetMapping("/{id}")
    public PurchaseResponse get(@PathVariable UUID id) {
        return PurchaseResponse.from(listPurchases.one(id));
    }

    /**
     * Registers a purchase, credits its stamps and opens new cards when one fills.
     *
     * @param request an existing or new buyer, day and items
     * @return the purchase and the buyer's cards
     */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public PurchaseResponse.Outcome register(@Valid @RequestBody PurchaseRequest request) {
        var customerId = request.customerId();
        var outcome = customerId != null
                ? registerPurchase.handle(customerId, request.purchasedOn(), request.lines())
                : registerPurchase.forNewCustomer(
                        Objects.requireNonNull(request.newCustomerName(), "newCustomerName"),
                        request.newCustomerPhone(),
                        request.purchasedOn(),
                        request.lines());
        return PurchaseResponse.from(outcome);
    }

    /**
     * Corrects the items and the day; the old stamps are reversed and the new ones credited.
     *
     * @param id purchase id
     * @param request the corrected day and items
     * @return the purchase and the buyer's cards
     */
    @PutMapping("/{id}")
    public PurchaseResponse.Outcome edit(@PathVariable UUID id, @Valid @RequestBody EditPurchaseRequest request) {
        return PurchaseResponse.from(changePurchase.edit(id, request.purchasedOn(), request.lines()));
    }

    /**
     * Cancels a purchase, keeping it in the history and reversing its stamps.
     *
     * @param id purchase id
     * @return the purchase and the buyer's cards
     */
    @PostMapping("/{id}/cancel")
    public PurchaseResponse.Outcome cancel(@PathVariable UUID id) {
        return PurchaseResponse.from(changePurchase.cancel(id));
    }

    /**
     * Checks a purchase as paid once the money is in; stamps do not change.
     *
     * @param id purchase id
     * @return the purchase
     */
    @PostMapping("/{id}/pay")
    public PurchaseResponse pay(@PathVariable UUID id) {
        return PurchaseResponse.from(checkPayment.pay(id));
    }

    /**
     * Takes back the payment check of a purchase marked paid by mistake.
     *
     * @param id purchase id
     * @return the purchase
     */
    @PostMapping("/{id}/unpay")
    public PurchaseResponse unpay(@PathVariable UUID id) {
        return PurchaseResponse.from(checkPayment.unpay(id));
    }
}
