package io.github.rovshandev.azaddress.parser;

/** The text could not be understood as an address. Thrown only by {@link AddressParser#parseOrThrow(String)}. */
public class InvalidAddressException extends IllegalArgumentException {

    private final String input;

    public InvalidAddressException(String input) {
        super("City or street not found in the address");       // no input in the message: it is personal data and ends up in logs
        this.input = input;
    }

    /** The text that was given to the parser. */
    public String input() {
        return input;
    }
}
