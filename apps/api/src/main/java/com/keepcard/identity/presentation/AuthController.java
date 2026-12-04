package com.keepcard.identity.presentation;

import com.keepcard.identity.application.GetAccount;
import com.keepcard.identity.application.LogIn;
import com.keepcard.identity.application.SignInWithGoogle;
import com.keepcard.identity.application.SignUp;
import com.keepcard.identity.presentation.AuthRequests.GoogleSignInRequest;
import com.keepcard.identity.presentation.AuthRequests.LogInRequest;
import com.keepcard.identity.presentation.AuthRequests.SignUpRequest;
import com.keepcard.identity.presentation.AuthResponses.AccountResponse;
import com.keepcard.identity.presentation.AuthResponses.AuthResponse;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Sign-up, login and the current account. */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final SignUp signUp;
    private final LogIn logIn;
    private final GetAccount getAccount;
    private final SignInWithGoogle signInWithGoogle;

    /**
     * Creates the controller.
     *
     * @param signUp sign-up use case
     * @param logIn login use case
     * @param getAccount current account use case
     * @param signInWithGoogle Google sign-in use case
     */
    public AuthController(SignUp signUp, LogIn logIn, GetAccount getAccount, SignInWithGoogle signInWithGoogle) {
        this.signUp = signUp;
        this.logIn = logIn;
        this.getAccount = getAccount;
        this.signInWithGoogle = signInWithGoogle;
    }

    /**
     * Creates a customer account.
     *
     * @param request name, email and password
     * @return the token and the new account
     */
    @PostMapping("/signup")
    @ResponseStatus(HttpStatus.CREATED)
    public AuthResponse signUp(@Valid @RequestBody SignUpRequest request) {
        return AuthResponse.from(signUp.handle(request.name(), request.email(), request.password(), request.phone()));
    }

    /**
     * Logs in with email and password.
     *
     * @param request email and password
     * @return the token and the account
     */
    @PostMapping("/login")
    public AuthResponse logIn(@Valid @RequestBody LogInRequest request) {
        return AuthResponse.from(logIn.handle(request.email(), request.password()));
    }

    /**
     * Signs in or signs up with a Google ID token obtained by the app.
     *
     * @param request the Google ID token
     * @return the token and the account
     */
    @PostMapping("/google")
    public AuthResponse signInWithGoogle(@Valid @RequestBody GoogleSignInRequest request) {
        return AuthResponse.from(signInWithGoogle.handle(request.idToken()));
    }

    /**
     * Returns the account of the bearer token.
     *
     * @param jwt the authenticated token
     * @return the account
     */
    @GetMapping("/me")
    public AccountResponse me(@AuthenticationPrincipal Jwt jwt) {
        return AccountResponse.from(getAccount.handle(UUID.fromString(jwt.getSubject())));
    }
}
