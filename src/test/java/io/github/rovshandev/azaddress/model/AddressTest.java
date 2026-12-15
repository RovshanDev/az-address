package io.github.rovshandev.azaddress.model;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

class AddressTest {

    @Test
    void addressesWithSameValuesAreEqual() {
        Address a = new Address("Bakı", "Nəsimi", "Nizami", "96", "12");
        Address b = new Address("Bakı", "Nəsimi", "Nizami", "96", "12");

        assertThat(a).isEqualTo(b);
        assertThat(a == b).isFalse();
        assertThat(a.hashCode()).isEqualTo(b.hashCode());
    }

    @Test
    void setKeepsOnlyOneCopyOfEqualAddresses() {
        Set<Address> addresses = new HashSet<>();
        addresses.add(new Address("Bakı", "Nəsimi", "Nizami", "96", "12"));
        addresses.add(new Address("Bakı", "Nəsimi", "Nizami", "96", "12"));

        assertThat(addresses).hasSize(1);
    }

    @Test
    void blankCityIsRejected() {
        assertThatThrownBy(() -> new Address("  ", "Nəsimi", "Nizami", "96", null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("city");
    }

    @Test
    void nullStreetIsRejected() {
        assertThatThrownBy(() -> new Address("Bakı", "Nəsimi", null, "96", null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("street");
    }

    @Test
    void blankApartmentBecomesNull() {
        Address address = new Address("Bakı", "Nəsimi", "Nizami", "96", "   ");

        assertThat(address.apartment()).isNull();
        assertThat(address.apartmentIfPresent()).isEmpty();
    }

    @Test
    void apartmentIfPresentReturnsValue() {
        Address address = new Address("Bakı", "Nəsimi", "Nizami", "96A", "12");

        assertThat(address.apartmentIfPresent()).contains("12");
    }
}
