package io.github.rovshandev.azaddress.normalize;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class LevenshteinTest {

    @ParameterizedTest(name = "{0} -> {1} = {2}")
    @CsvSource({
        "'',       '',       0",
        "'',       abc,      3",
        "abc,      abc,      0",
        "agcebedi, agcabedi, 1",
        "sumqayt,  sumqayit, 1",
        "qax,      qazax,    2",
        "kitten,   sitting,  3"
    })
    void countsMinimumEdits(String a, String b, int expected) {
        assertThat(Levenshtein.distance(a, b)).isEqualTo(expected);
        assertThat(Levenshtein.distance(b, a)).isEqualTo(expected); // symmetric
    }
}
