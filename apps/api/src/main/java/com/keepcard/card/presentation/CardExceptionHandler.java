package com.keepcard.card.presentation;

import com.keepcard.card.application.CustomerNotFoundException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/** Maps card errors to RFC 9457 problem details. */
@RestControllerAdvice(assignableTypes = AdminCardController.class)
public class CardExceptionHandler {

    /**
     * Issuing to a customer id that does not exist.
     *
     * @param exception the error
     * @return 404 Not Found
     */
    @ExceptionHandler
    public ProblemDetail customerNotFound(CustomerNotFoundException exception) {
        var problem = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, "Customer not found");
        problem.setProperty("code", "customer-not-found");
        return problem;
    }
}
