package io.github.rovshandev.azaddress.geocode;

/** The map service did not answer properly. This is different from "address not found", which is an empty Optional. */
public class GeocodingException extends RuntimeException {

    public GeocodingException(String message) {
        super(message);
    }

    public GeocodingException(String message, Throwable cause) {
        super(message, cause);
    }
}
