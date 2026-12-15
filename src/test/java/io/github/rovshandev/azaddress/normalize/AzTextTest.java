package io.github.rovshandev.azaddress.normalize;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class AzTextTest {

    @Test
    void cleanTrimsCollapsesSpacesAndLowerCases() {
        assertThat(AzText.clean("  Bakı    ŞƏHƏRİ ")).isEqualTo("bakı şəhəri");
    }

    @Test
    void cleanUsesAzerbaijaniRulesForDottedAndDotlessI() {
        assertThat(AzText.clean("BAKI")).isEqualTo("bakı");
        assertThat(AzText.clean("İÇƏRİŞƏHƏR")).isEqualTo("içərişəhər");
    }

    @ParameterizedTest
    @CsvSource({
        "Xətai,    xetai",
        "XƏTAİ,    xetai",
        "Xetai,    xetai",
        "Bakı,     baki",
        "Baki,     baki",
        "Şirvan,   sirvan",
        "Shirvan,  sirvan",
        "Sabunçu,  sabuncu",
        "Qaradağ,  qaradag"
    })
    void foldGivesSameKeyForDifferentSpellings(String input, String expectedKey) {
        assertThat(AzText.fold(input)).isEqualTo(expectedKey);
    }

    @ParameterizedTest
    @CsvSource({
        "Xətai,     Khatai",
        "Gəncə,     Ganja",
        "Qəbələ,    Gabala",
        "Lənkəran,  Lankaran",
        "Şamaxı,    Shamakhi",
        "Naxçıvan,  Nakhchivan",
        "Cəlilabad, Jalilabad"
    })
    void englishKeyMatchesCommonEnglishSpelling(String azerbaijani, String english) {
        assertThat(AzText.englishKey(azerbaijani)).isEqualTo(AzText.fold(english));
    }
}
