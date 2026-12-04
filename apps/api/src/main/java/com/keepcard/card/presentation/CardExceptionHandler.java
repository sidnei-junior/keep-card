package com.keepcard.card.presentation;

import com.keepcard.card.application.CustomerAlreadyLinkedException;
import com.keepcard.card.application.CustomerNotFoundException;
import com.keepcard.card.application.UnknownAccountException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/** Maps card errors to RFC 9457 problem details. */
@RestControllerAdvice(assignableTypes = {AdminCardController.class, AdminCustomerController.class})
public class CardExceptionHandler {

    /**
     * A customer id that does not exist.
     *
     * @param exception the error
     * @return 404 Not Found
     */
    @ExceptionHandler
    public ProblemDetail customerNotFound(CustomerNotFoundException exception) {
        return problem(HttpStatus.NOT_FOUND, "Customer not found", "customer-not-found");
    }

    /**
     * Linking to an account id that does not exist.
     *
     * @param exception the error
     * @return 404 Not Found
     */
    @ExceptionHandler
    public ProblemDetail accountNotFound(UnknownAccountException exception) {
        return problem(HttpStatus.NOT_FOUND, "Account not found", "account-not-found");
    }

    /**
     * Linking a customer that already has an account.
     *
     * @param exception the error
     * @return 409 Conflict
     */
    @ExceptionHandler
    public ProblemDetail alreadyLinked(CustomerAlreadyLinkedException exception) {
        return problem(HttpStatus.CONFLICT, "Customer already linked to an account", "customer-already-linked");
    }

    private static ProblemDetail problem(HttpStatus status, String detail, String code) {
        var problem = ProblemDetail.forStatusAndDetail(status, detail);
        problem.setProperty("code", code);
        return problem;
    }
}
