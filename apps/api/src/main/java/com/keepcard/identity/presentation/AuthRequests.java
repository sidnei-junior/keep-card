package com.keepcard.identity.presentation;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.jspecify.annotations.Nullable;

/** Request bodies of the authentication endpoints. */
public final class AuthRequests {

    /** Shortest password accepted. */
    public static final int MIN_PASSWORD_LENGTH = 8;

    /** Longest password accepted; BCrypt ignores bytes after 72. */
    public static final int MAX_PASSWORD_LENGTH = 72;

    /** Longest display name accepted. */
    public static final int MAX_NAME_LENGTH = 120;

    /**
     * Phone as typed: 10 to 13 digits with any separators between them; the card module keeps only the digits.
     */
    public static final String PHONE_PATTERN = "^\\D*(\\d\\D*){10,13}$";

    /** Longest email accepted (RFC 5321). */
    public static final int MAX_EMAIL_LENGTH = 254;

    private AuthRequests() {}

    /**
     * Body of {@code POST /api/auth/signup}.
     *
     * @param name display name
     * @param email email
     * @param password raw password
     * @param phone optional phone, any format with 10 to 13 digits
     */
    public record SignUpRequest(
            @NotBlank @Size(max = MAX_NAME_LENGTH) String name,
            @NotBlank @Email @Size(max = MAX_EMAIL_LENGTH) String email,

            @NotBlank @Size(min = MIN_PASSWORD_LENGTH, max = MAX_PASSWORD_LENGTH)
            String password,

            @Nullable @Pattern(regexp = PHONE_PATTERN) String phone) {}

    /**
     * Body of {@code POST /api/auth/login}.
     *
     * @param email email
     * @param password raw password
     */
    public record LogInRequest(
            @NotBlank String email, @NotBlank String password) {}

    /**
     * Body of {@code POST /api/auth/google}.
     *
     * @param idToken Google ID token obtained by the app
     */
    public record GoogleSignInRequest(@NotBlank String idToken) {}
}
