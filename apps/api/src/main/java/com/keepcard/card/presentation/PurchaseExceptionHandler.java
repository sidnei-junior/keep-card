package com.keepcard.card.presentation;

import com.keepcard.card.application.CustomerNotFoundException;
import com.keepcard.card.application.NegativeBalanceException;
import com.keepcard.card.application.ProductUnavailableException;
import com.keepcard.card.application.PurchaseCancelledException;
import com.keepcard.card.application.PurchaseDateInFutureException;
import com.keepcard.card.application.PurchaseNotFoundException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/** Maps purchase errors to RFC 9457 problem details. */
@RestControllerAdvice(assignableTypes = AdminPurchaseController.class)
public class PurchaseExceptionHandler {

    /**
     * A buyer that does not exist.
     *
     * @param exception the error
     * @return 404 Not Found
     */
    @ExceptionHandler
    public ProblemDetail customerNotFound(CustomerNotFoundException exception) {
        return problem(HttpStatus.NOT_FOUND, "Customer not found", "customer-not-found");
    }

    /**
     * A purchase id that does not exist.
     *
     * @param exception the error
     * @return 404 Not Found
     */
    @ExceptionHandler
    public ProblemDetail purchaseNotFound(PurchaseNotFoundException exception) {
        return problem(HttpStatus.NOT_FOUND, "Purchase not found", "purchase-not-found");
    }

    /**
     * A product that does not exist or is inactive; {@code productId} tells which.
     *
     * @param exception the error
     * @return 400 Bad Request
     */
    @ExceptionHandler
    public ProblemDetail productUnavailable(ProductUnavailableException exception) {
        var problem = problem(HttpStatus.BAD_REQUEST, "Product not available", "product-unavailable");
        problem.setProperty("productId", exception.productId());
        return problem;
    }

    /**
     * A day after today.
     *
     * @param exception the error
     * @return 400 Bad Request
     */
    @ExceptionHandler
    public ProblemDetail dateInFuture(PurchaseDateInFutureException exception) {
        return problem(HttpStatus.BAD_REQUEST, "Purchase date is in the future", "purchase-date-in-future");
    }

    /**
     * Editing or cancelling a cancelled purchase.
     *
     * @param exception the error
     * @return 409 Conflict
     */
    @ExceptionHandler
    public ProblemDetail cancelled(PurchaseCancelledException exception) {
        return problem(HttpStatus.CONFLICT, "Purchase is cancelled", "purchase-cancelled");
    }

    /**
     * A change that would take back stamps the customer no longer has.
     *
     * @param exception the error
     * @return 409 Conflict
     */
    @ExceptionHandler
    public ProblemDetail negativeBalance(NegativeBalanceException exception) {
        return problem(HttpStatus.CONFLICT, "The customer would end with a negative balance", "negative-balance");
    }

    /**
     * Items the domain rejects, such as the same product twice.
     *
     * @param exception the error
     * @return 400 Bad Request
     */
    @ExceptionHandler
    public ProblemDetail invalidPurchase(IllegalArgumentException exception) {
        return problem(HttpStatus.BAD_REQUEST, exception.getMessage(), "invalid-purchase");
    }

    private static ProblemDetail problem(HttpStatus status, String detail, String code) {
        var problem = ProblemDetail.forStatusAndDetail(status, detail);
        problem.setProperty("code", code);
        return problem;
    }
}
