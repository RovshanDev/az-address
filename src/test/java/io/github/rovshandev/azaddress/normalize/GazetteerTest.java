package io.github.rovshandev.azaddress.normalize;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class GazetteerTest {

    private final Gazetteer gazetteer = new Gazetteer();

    @ParameterizedTest
    @ValueSource(strings = {"Bakı", "baki", "BAKI", " Baki "})
    void findsBakuInAnySpelling(String raw) {
        assertThat(gazetteer.city(raw)).contains("Bakı");
    }

    @Test
    void findsDistrictWrittenWithoutAzerbaijaniLetters() {
        assertThat(gazetteer.district("xetai")).contains("Xətai");
        assertThat(gazetteer.district("Nesimi")).contains("Nəsimi");
    }

    @Test
    void findsRayonsAndKnowsWhichCityTheDistrictsBelongTo() {
        assertThat(gazetteer.region("agcabedi")).contains("Ağcabədi");
        assertThat(gazetteer.region("SHAMAXI")).contains("Şamaxı");
        assertThat(gazetteer.city("Naftalan")).contains("Naftalan");
        assertThat(gazetteer.cityOfDistricts()).contains("Bakı");
    }

    @Test
    void toleratesOneTypoInLongNames() {
        assertThat(gazetteer.region("agcebedi")).contains("Ağcabədi");
        assertThat(gazetteer.city("Sumqayt")).contains("Sumqayıt");
    }

    @Test
    void shortNamesMustMatchExactly() {
        assertThat(gazetteer.region("qaz")).isEmpty(); // "Qax" is 1 edit away, but 3 letters is too short
    }

    @Test
    void ambiguousTypoMatchesNothing() {
        Gazetteer custom = new Gazetteer(java.util.List.of("Abcdef", "Abcdeg"), java.util.List.of());

        assertThat(custom.city("abcdex")).isEmpty(); // 1 edit from both names: refuse to guess
    }

    @Test
    void findsEnglishSpellings() {
        assertThat(gazetteer.city("Baku")).contains("Bakı");
        assertThat(gazetteer.city("Ganja")).contains("Gəncə");
        assertThat(gazetteer.city("Sumgait")).contains("Sumqayıt"); // English spelling with one letter less
        assertThat(gazetteer.district("Khatai")).contains("Xətai");
        assertThat(gazetteer.district("Garadagh")).contains("Qaradağ");
        assertThat(gazetteer.region("Gabala")).contains("Qəbələ");
        assertThat(gazetteer.region("Shamakhi")).contains("Şamaxı");
    }

    @Test
    void returnsEmptyForUnknownNames() {
        assertThat(gazetteer.city("Paris")).isEmpty();
        assertThat(gazetteer.district("Manhattan")).isEmpty();
    }

    @Test
    void acceptsCustomLists() {
        Gazetteer custom = new Gazetteer(List.of("Quba"), List.of("Qırmızı Qəsəbə"));

        assertThat(custom.city("quba")).contains("Quba");
        assertThat(custom.district("qirmizi qesebe")).contains("Qırmızı Qəsəbə");
        assertThat(custom.city("Bakı")).isEmpty();
        assertThat(custom.cityOfDistricts()).isEmpty();
    }
}
