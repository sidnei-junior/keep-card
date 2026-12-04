package com.keepcard.card.presentation;

import com.keepcard.card.application.CustomerNotFoundException;
import com.keepcard.card.application.CustomerNotLinkedException;
import com.keepcard.card.application.RedemptionCancelledException;
import com.keepcard.card.application.RedemptionNotFoundException;
import com.keepcard.card.application.RewardUnavailableException;
import com.keepcard.card.domain.InsufficientStampsException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/** Maps redemption errors to RFC 9457 problem details. */
@RestControllerAdvice(assignableTypes = AdminRedemptionController.class)
public class RedemptionExceptionHandler {

    /**
     * A customer that does not exist.
     *
     * @param exception the error
     * @return 404 Not Found
     */
    @ExceptionHandler
    public ProblemDetail customerNotFound(CustomerNotFoundException exception) {
        return problem(HttpStatus.NOT_FOUND, "Customer not found", "customer-not-found");
    }

    /**
     * A customer without an account.
     *
     * @param exception the error
     * @return 409 Conflict
     */
    @ExceptionHandler
    public ProblemDetail notLinked(CustomerNotLinkedException exception) {
        return problem(HttpStatus.CONFLICT, "Only customers with an account redeem rewards", "customer-not-linked");
    }

    /**
     * A product that does not exist, is inactive or is not a reward.
     *
     * @param exception the error
     * @return 400 Bad Request
     */
    @ExceptionHandler
    public ProblemDetail rewardUnavailable(RewardUnavailableException exception) {
        return problem(HttpStatus.BAD_REQUEST, "Reward not available", "reward-unavailable");
    }

    /**
     * Not enough stamps; {@code cost} and {@code available} are in hundredths.
     *
     * @param exception the error
     * @return 409 Conflict
     */
    @ExceptionHandler
    public ProblemDetail insufficientStamps(InsufficientStampsException exception) {
        var problem = problem(HttpStatus.CONFLICT, "Not enough stamps", "insufficient-stamps");
        problem.setProperty("cost", exception.cost());
        problem.setProperty("available", exception.available());
        return problem;
    }

    /**
     * A redemption id that does not exist.
     *
     * @param exception the error
     * @return 404 Not Found
     */
    @ExceptionHandler
    public ProblemDetail redemptionNotFound(RedemptionNotFoundException exception) {
        return problem(HttpStatus.NOT_FOUND, "Redemption not found", "redemption-not-found");
    }

    /**
     * Cancelling a redemption twice.
     *
     * @param exception the error
     * @return 409 Conflict
     */
    @ExceptionHandler
    public ProblemDetail cancelled(RedemptionCancelledException exception) {
        return problem(HttpStatus.CONFLICT, "Redemption is cancelled", "redemption-cancelled");
    }

    private static ProblemDetail problem(HttpStatus status, String detail, String code) {
        var problem = ProblemDetail.forStatusAndDetail(status, detail);
        problem.setProperty("code", code);
        return problem;
    }
}
