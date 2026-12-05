package com.keepcard.card.application;

import com.keepcard.card.domain.Customer;
import com.keepcard.card.domain.Redemption;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

/**
 * The stamps of every customer linked to one account: an account may own its sign-up customer and anonymous customers
 * an admin linked later, and rewards are paid from all of them, oldest card first.
 */
public class AccountStamps {

    private final CustomerRepository customers;
    private final CustomerCards customerCards;

    /**
     * Creates the service.
     *
     * @param customers customer storage
     * @param customerCards reads each customer's cards and stamps
     */
    public AccountStamps(CustomerRepository customers, CustomerCards customerCards) {
        this.customers = customers;
        this.customerCards = customerCards;
    }

    /**
     * Locks every customer of the account, in id order so concurrent changes never deadlock, and reads their stamps.
     *
     * @param accountId the account
     * @return the stamps, oldest card first
     */
    public Snapshot lock(UUID accountId) {
        var owners = customers.findAllByAccountIds(List.of(accountId)).stream()
                .map(Customer::id)
                .sorted()
                .map(id -> customers.lockById(id).orElseThrow(() -> new CustomerNotFoundException(id)))
                .toList();
        return read(owners);
    }

    /**
     * Reads the stamps of every customer of the account without locking.
     *
     * @param accountId the account
     * @return the stamps, oldest card first
     */
    public Snapshot of(UUID accountId) {
        return read(customers.findAllByAccountIds(List.of(accountId)));
    }

    private Snapshot read(List<Customer> owners) {
        var holdings = owners.stream()
                .map(owner -> new Holding(
                        owner.id(),
                        customerCards.of(owner.id()),
                        customerCards.earned(owner.id()) - customerCards.redeemed(owner.id())))
                .sorted(Comparator.comparingLong(Holding::oldestCard))
                .toList();
        return new Snapshot(holdings);
    }

    /**
     * One customer's cards and what they can still spend.
     *
     * @param customerId the customer
     * @param cards the cards, oldest first
     * @param available stamps not spent yet, in hundredths
     */
    public record Holding(UUID customerId, List<CardStamps> cards, int available) {

        /**
         * Validates the fields.
         *
         * @param customerId the customer
         * @param cards the cards, oldest first
         * @param available stamps not spent yet, in hundredths
         */
        public Holding {
            cards = List.copyOf(cards);
        }

        long oldestCard() {
            return cards.isEmpty() ? Long.MAX_VALUE : cards.getFirst().card().number();
        }
    }

    /**
     * The account's stamps at one moment.
     *
     * @param holdings one per customer, oldest card first
     */
    public record Snapshot(List<Holding> holdings) {

        /**
         * Validates the fields.
         *
         * @param holdings one per customer, oldest card first
         */
        public Snapshot {
            holdings = List.copyOf(holdings);
        }

        /**
         * Stamps the account can spend.
         *
         * @return hundredths of a stamp, never negative
         */
        public int available() {
            return Math.max(holdings.stream().mapToInt(Holding::available).sum(), 0);
        }

        /**
         * What each customer can spend, in the order they pay.
         *
         * @return the balances
         */
        public List<Redemption.Balance> balances() {
            return holdings.stream()
                    .map(holding -> new Redemption.Balance(holding.customerId(), holding.available()))
                    .toList();
        }

        /**
         * Every card of the account.
         *
         * @return the cards, oldest customer first
         */
        public List<CardStamps> cards() {
            return holdings.stream()
                    .flatMap(holding -> holding.cards().stream())
                    .toList();
        }
    }
}
