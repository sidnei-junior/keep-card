package com.keepcard.production.presentation;

import com.keepcard.production.application.ProductionDateInFutureException;
import com.keepcard.production.application.UnknownProductException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/** Maps production errors to RFC 9457 problem details. */
@RestControllerAdvice(assignableTypes = AdminProductionController.class)
public class ProductionExceptionHandler {

    /**
     * A product the catalog does not have; {@code productId} tells which.
     *
     * @param exception the error
     * @return 400 Bad Request
     */
    @ExceptionHandler
    public ProblemDetail unknownProduct(UnknownProductException exception) {
        var problem = problem("Unknown product", "product-not-found");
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
    public ProblemDetail dayInFuture(ProductionDateInFutureException exception) {
        return problem("Production day is in the future", "production-date-in-future");
    }

    private static ProblemDetail problem(String detail, String code) {
        var problem = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, detail);
        problem.setProperty("code", code);
        return problem;
    }
}
