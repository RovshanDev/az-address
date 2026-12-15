package io.github.rovshandev.azaddress.model;

import java.util.Optional;

/**
 * A parsed Azerbaijani address.
 *
 * <p>Immutable: once created, the values never change. Two addresses with the same values are
 * equal, so a {@code Set<Address>} removes duplicates.
 *
 * @param city      city, e.g. "Bakı" (required)
 * @param district  district, e.g. "Nəsimi" (may be null)
 * @param street    street, e.g. "Nizami" (required)
 * @param building  building number as text, e.g. "96", "96A", "12/4" (may be null)
 * @param apartment apartment number as text (may be null; blank input becomes null)
 */
public record Address(String city, String district, String street, String building, String apartment) {

    public Address {
        if (city == null || city.isBlank()) {
            throw new IllegalArgumentException("city must not be blank");
        }
        if (street == null || street.isBlank()) {
            throw new IllegalArgumentException("street must not be blank");
        }
        if (apartment != null && apartment.isBlank()) {
            apartment = null;
        }
    }

    /** Returns the apartment if the address has one, otherwise an empty Optional. */
    public Optional<String> apartmentIfPresent() {
        return Optional.ofNullable(apartment);
    }
}
