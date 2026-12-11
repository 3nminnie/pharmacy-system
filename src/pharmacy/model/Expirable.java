package pharmacy.model;

import java.time.LocalDate;

/**
 * Interface for anything that has an expiry date.
 * Medicine implements it, so the system can ask any item "are you expired?".
 */
public interface Expirable {

    LocalDate getExpiryDate();

    boolean isExpired();

    /** Days left until expiry (negative if already expired). */
    long daysToExpiry();

    /** True if not expired yet but it will expire within the given number of days. */
    default boolean isExpiringWithin(int days) {
        return !isExpired() && daysToExpiry() <= days;
    }
}
