package com.keepcard.catalog.presentation;

import com.keepcard.catalog.application.ProductNameTakenException;
import com.keepcard.catalog.application.ProductNotFoundException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/** Maps catalog errors to RFC 9457 problem details. */
@RestControllerAdvice(assignableTypes = AdminProductController.class)
public class CatalogExceptionHandler {

    /**
     * Unknown product id.
     *
     * @param exception the error
     * @return 404 Not Found
     */
    @ExceptionHandler
    public ProblemDetail productNotFound(ProductNotFoundException exception) {
        return problem(HttpStatus.NOT_FOUND, "Product not found", "product-not-found");
    }

    /**
     * Name used by another product.
     *
     * @param exception the error
     * @return 409 Conflict
     */
    @ExceptionHandler
    public ProblemDetail productNameTaken(ProductNameTakenException exception) {
        return nameTaken();
    }

    /**
     * Two admins saving the same name at once: the unique index catches what the use case check missed.
     *
     * @param exception the error
     * @return 409 Conflict
     */
    @ExceptionHandler
    public ProblemDetail dataIntegrityViolation(DataIntegrityViolationException exception) {
        return nameTaken();
    }

    private static ProblemDetail nameTaken() {
        return problem(HttpStatus.CONFLICT, "Product name already in use", "product-name-taken");
    }

    private static ProblemDetail problem(HttpStatus status, String detail, String code) {
        var problem = ProblemDetail.forStatusAndDetail(status, detail);
        problem.setProperty("code", code);
        return problem;
    }
}
