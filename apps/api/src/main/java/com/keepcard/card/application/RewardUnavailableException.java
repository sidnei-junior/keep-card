package com.keepcard.card.application;

import java.util.UUID;

/** Thrown when a product does not exist, is inactive or is not a reward. */
public class RewardUnavailableException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    /**
     * Creates the exception.
     *
     * @param id the product
     */
    public RewardUnavailableException(UUID id) {
        super("Product is not an available reward: " + id);
    }
}
