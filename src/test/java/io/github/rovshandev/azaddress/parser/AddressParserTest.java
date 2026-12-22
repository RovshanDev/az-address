package io.github.rovshandev.azaddress.parser;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.rovshandev.azaddress.model.Address;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

class AddressParserTest {

    private final AddressParser parser = new AddressParser();

    @ParameterizedTest(name = "{0}")
    @CsvSource(delimiter = '|', nullValues = "-", textBlock = """
        Bakı şəhəri, Nəsimi rayonu, Nizami küçəsi 96, mənzil 12 | Bakı     | Nəsimi | Nizami | 96   | 12
        Baki s., Nesimi r-nu, Nizami kuc. 96, m.12              | Bakı     | Nəsimi | Nizami | 96   | 12
        nizami kuc 96 menzil 12 nesimi baki                     | Bakı     | Nəsimi | Nizami | 96   | 12
        BAKI ŞƏHƏRİ, XƏTAİ R-NU, 28 MAY KÜÇ. 15                 | Bakı     | Xətai  | 28 May | 15   | -
        Xətai, 28 May 15                                        | Bakı     | Xətai  | 28 May | 15   | -
        Sumqayıt ş., Sülh küç. 12/4                             | Sumqayıt | -      | Sülh   | 12/4 | -
        küç. Nizami 96A, Bakı                                   | Bakı     | -      | Nizami | 96A  | -
        Bakı, Nizami 96                                         | Bakı     | -      | Nizami | 96   | -
        Ağcabədi, Nizami küç. 5                                 | Ağcabədi | -        | Nizami        | 5  | -
        agcabedi seheri, nizami kuc 5                           | Ağcabədi | -        | Nizami        | 5  | -
        Ağcabədi rayonu, Nizami küç. 5                          | Ağcabədi | Ağcabədi | Nizami        | 5  | -
        Naftalan ş., Heydər Əliyev pr. 3                        | Naftalan | -        | Heydər Əliyev | 3  | -
        Bakı, Babək 12                                          | Bakı     | -        | Babək         | 12 | -
        agcebedi seheri, nizami kuc 5                           | Ağcabədi | -        | Nizami        | 5  | -
        Sumqayt, Sülh küç. 12                                   | Sumqayıt | -        | Sülh          | 12 | -
        Nizami street 96, Nasimi district, Baku                 | Bakı     | Nəsimi   | Nizami        | 96 | -
        Khatai, 28 May 15                                       | Bakı     | Xətai    | 28 May        | 15 | -
        Ganja, Ataturk ave. 25, apt. 3                          | Gəncə    | -        | Ataturk       | 25 | 3
        Bakı Xətai Babək pr 12                                  | Bakı     | Xətai    | Babək         | 12 | -
        baki nesimi nizami kuc 96                               | Bakı     | Nəsimi   | Nizami        | 96 | -
        Bakı Nizami Gəncəvi küç 5                               | Bakı     | -        | Nizami Gəncəvi | 5 | -
        Bakı Nəsimi küç. 7                                      | Bakı     | -        | Nəsimi        | 7  | -
        Bakı 28 May küç. 15                                     | Bakı     | -        | 28 May        | 15 | -
        Gəncə Nizami Gəncəvi küç 5                              | Gəncə    | -        | Nizami Gəncəvi | 5 | -
        Lankaran city, Hazi Aslanov st 10                       | Lənkəran | -        | Hazi Aslanov  | 10 | -
        """)
    void parsesCommonSpellings(String raw, String city, String district, String street,
                               String building, String apartment) {
        assertThat(parser.parse(raw)).contains(new Address(city, district, street, building, apartment));
    }

    @Test
    void differentSpellingsOfOneAddressBecomeOneAddress() {
        Set<Address> unique = Stream.of(
                        "Bakı şəhəri, Nəsimi rayonu, Nizami küçəsi 96, mənzil 12",
                        "Baki s., Nesimi r-nu, Nizami kuc. 96, m.12",
                        "nizami kuc 96 menzil 12 nesimi baki",
                        "Nizami street 96, Nasimi district, Baku, apt 12")
                .map(parser::parse)
                .flatMap(java.util.Optional::stream)
                .collect(Collectors.toSet());

        assertThat(unique).hasSize(1);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   ", "Bakı, Nəsimi r-nu", "salam dünya"})
    void returnsEmptyWhenCityOrStreetIsMissing(String raw) {
        assertThat(parser.parse(raw)).isEmpty();
    }

    @Test
    void parseOrThrowKeepsTheInputButNotInTheMessage() {
        assertThat(parser.parseOrThrow("Bakı, Nizami 96").street()).isEqualTo("Nizami");
        assertThatThrownBy(() -> parser.parseOrThrow("salam dünya"))
                .isInstanceOfSatisfying(InvalidAddressException.class, e -> {
                    assertThat(e.input()).isEqualTo("salam dünya");
                    assertThat(e.getMessage()).doesNotContain("salam");
                });
    }
}
