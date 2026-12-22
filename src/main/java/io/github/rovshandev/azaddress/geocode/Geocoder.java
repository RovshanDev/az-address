package io.github.rovshandev.azaddress.geocode;

import io.github.rovshandev.azaddress.model.Address;
import java.util.Optional;

/** Finds an address on the map. An interface, so a test or another map service can take Nominatim's place. */
@FunctionalInterface
public interface Geocoder {

    /**
     * @return the point, or an empty Optional when the service does not know the address
     * @throws GeocodingException when the service could not be asked (network error, HTTP error)
     */
    Optional<GeoPoint> geocode(Address address);
}
