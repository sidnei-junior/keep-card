package com.keepcard.card.application;

import java.util.List;

/**
 * One page of a longer list.
 *
 * @param items the items of the page; empty past the end
 * @param total how many items the whole list has
 * @param <T> what is listed
 */
public record Paged<T>(List<T> items, long total) {

    /** Copies the items. */
    public Paged {
        items = List.copyOf(items);
    }
}
