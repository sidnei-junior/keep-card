package com.keepcard.identity.infra;

import com.keepcard.identity.application.EnsureAdmin;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

/**
 * Creates the first admin from {@code keepcard.admin.email} and {@code keepcard.admin.password} at startup. Does
 * nothing when either is empty.
 */
@Component
public class AdminBootstrap implements ApplicationRunner {

    private static final Logger LOGGER = LoggerFactory.getLogger(AdminBootstrap.class);

    private final EnsureAdmin ensureAdmin;
    private final String email;
    private final String password;

    /**
     * Creates the bootstrap.
     *
     * @param ensureAdmin admin creation use case
     * @param email admin email, may be empty
     * @param password admin password, may be empty
     */
    public AdminBootstrap(
            EnsureAdmin ensureAdmin,
            @Value("${keepcard.admin.email:}") String email,
            @Value("${keepcard.admin.password:}") String password) {
        this.ensureAdmin = ensureAdmin;
        this.email = email;
        this.password = password;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (email.isBlank() || password.isBlank()) {
            LOGGER.info("Admin bootstrap skipped: ADMIN_EMAIL or ADMIN_PASSWORD not set");
            return;
        }
        switch (ensureAdmin.handle(email, password)) {
            case CREATED -> LOGGER.info("Admin account created for {}", email);
            case ALREADY_ADMIN -> LOGGER.debug("Admin account already exists for {}", email);
            case EMAIL_TAKEN_BY_CUSTOMER -> LOGGER.warn("Admin not created: {} belongs to a customer account", email);
        }
    }
}
