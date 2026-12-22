package io.github.rovshandev.azaddress.geocode;

import io.github.rovshandev.azaddress.model.Address;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Remembers answers of another {@link Geocoder} (decorator pattern): the same building is asked only once.
 * "Not found" is remembered too; errors are not, so they can be tried again.
 *
 * <p>Keeps at most {@code maxEntries} answers and forgets the least recently used one first.
 */
public final class CachingGeocoder implements Geocoder {

    private final Geocoder delegate;
    private final Map<Address, Optional<GeoPoint>> cache;

    public CachingGeocoder(Geocoder delegate, int maxEntries) {
        if (maxEntries < 1) {
            throw new IllegalArgumentException("maxEntries must be positive: " + maxEntries);
        }
        this.delegate = delegate;
        this.cache = new LinkedHashMap<>(16, 0.75f, true) {     // true: order by last access, not by insertion
            @Override
            protected boolean removeEldestEntry(Map.Entry<Address, Optional<GeoPoint>> eldest) {
                return size() > maxEntries;
            }
        };
    }

    @Override
    public Optional<GeoPoint> geocode(Address address) {
        // Two apartments of one building are the same point, so the apartment is not part of the key.
        Address key = new Address(address.city(), address.district(), address.street(), address.building(), null);
        synchronized (cache) {
            Optional<GeoPoint> known = cache.get(key);
            if (known != null) {
                return known;
            }
        }
        Optional<GeoPoint> answer = delegate.geocode(key);      // outside the lock: a slow call must not block others
        synchronized (cache) {
            cache.put(key, answer);
        }
        return answer;
    }
}
