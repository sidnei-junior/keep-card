package com.keepcard.identity.presentation;

import com.keepcard.identity.application.AccountNotFoundException;
import com.keepcard.identity.application.EmailAlreadyRegisteredException;
import com.keepcard.identity.application.GoogleSignInDisabledException;
import com.keepcard.identity.application.InvalidCredentialsException;
import com.keepcard.identity.application.InvalidGoogleTokenException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/** Maps identity errors to RFC 9457 problem details. */
@RestControllerAdvice(assignableTypes = AuthController.class)
public class AuthExceptionHandler {

    /**
     * Sign-up with an email that already has an account.
     *
     * @param exception the error
     * @return 409 Conflict
     */
    @ExceptionHandler
    public ProblemDetail emailAlreadyRegistered(EmailAlreadyRegisteredException exception) {
        return problem(HttpStatus.CONFLICT, "Email already registered", "email-already-registered");
    }

    /**
     * Wrong email or password.
     *
     * @param exception the error
     * @return 401 Unauthorized
     */
    @ExceptionHandler
    public ProblemDetail invalidCredentials(InvalidCredentialsException exception) {
        return problem(HttpStatus.UNAUTHORIZED, "Invalid email or password", "invalid-credentials");
    }

    /**
     * Token for an account that no longer exists.
     *
     * @param exception the error
     * @return 401 Unauthorized
     */
    @ExceptionHandler
    public ProblemDetail accountNotFound(AccountNotFoundException exception) {
        return problem(HttpStatus.UNAUTHORIZED, "Account not found", "account-not-found");
    }

    /**
     * Google sign-in without configured client ids.
     *
     * @param exception the error
     * @return 503 Service Unavailable
     */
    @ExceptionHandler
    public ProblemDetail googleSignInDisabled(GoogleSignInDisabledException exception) {
        return problem(HttpStatus.SERVICE_UNAVAILABLE, "Google sign-in is not configured", "google-sign-in-disabled");
    }

    /**
     * Invalid Google ID token.
     *
     * @param exception the error
     * @return 401 Unauthorized
     */
    @ExceptionHandler
    public ProblemDetail invalidGoogleToken(InvalidGoogleTokenException exception) {
        return problem(HttpStatus.UNAUTHORIZED, "Invalid Google token", "invalid-google-token");
    }

    private static ProblemDetail problem(HttpStatus status, String detail, String code) {
        var problem = ProblemDetail.forStatusAndDetail(status, detail);
        problem.setProperty("code", code);
        return problem;
    }
}
