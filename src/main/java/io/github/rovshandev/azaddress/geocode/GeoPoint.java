package io.github.rovshandev.azaddress.geocode;

/**
 * A point on the map (WGS 84, the system used by GPS and by web maps).
 *
 * @param latitude  -90 to 90, Bakı is about 40.4
 * @param longitude -180 to 180, Bakı is about 49.9
 */
public record GeoPoint(double latitude, double longitude) {

    public GeoPoint {
        if (!(latitude >= -90 && latitude <= 90)) {
            throw new IllegalArgumentException("latitude must be between -90 and 90: " + latitude);
        }
        if (!(longitude >= -180 && longitude <= 180)) {
            throw new IllegalArgumentException("longitude must be between -180 and 180: " + longitude);
        }
    }
}
