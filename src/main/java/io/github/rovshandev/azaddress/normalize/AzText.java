package io.github.rovshandev.azaddress.normalize;

import java.util.Locale;
import java.util.Objects;

/** Text helpers for Azerbaijani input. */
public final class AzText {

    private static final Locale AZ = Locale.forLanguageTag("az");

    private AzText() {
        // utility class: no instances
    }

    /** Trims, collapses repeated whitespace and lower-cases with Azerbaijani rules ("BAKI" -> "bakı"). */
    public static String clean(String text) {
        Objects.requireNonNull(text, "text must not be null");
        return text.strip().replaceAll("\\s+", " ").toLowerCase(AZ);
    }

    /**
     * Folds text to a comparison key without Azerbaijani-specific letters, so that "Xətai", "XƏTAİ" and
     * "Xetai" all give "xetai". Also maps the common Latin spellings "sh" and "ch" ("Shirvan" -> "sirvan").
     */
    public static String fold(String text) {
        String lower = clean(text).replace("sh", "s").replace("ch", "c");
        StringBuilder result = new StringBuilder(lower.length());
        for (char ch : lower.toCharArray()) {
            result.append(switch (ch) {
                case 'ə' -> 'e';
                case 'ı' -> 'i';
                case 'ö' -> 'o';
                case 'ü' -> 'u';
                case 'ş' -> 's';
                case 'ç' -> 'c';
                case 'ğ' -> 'g';
                default -> ch;
            });
        }
        return result.toString();
    }

    /**
     * Key for the common English spelling of an Azerbaijani name, so that "Xətai" and "Khatai",
     * "Gəncə" and "Ganja", "Qəbələ" and "Gabala" can be matched. Result is folded like {@link #fold}.
     */
    public static String englishKey(String text) {
        String lower = clean(text);
        StringBuilder result = new StringBuilder(lower.length() + 4);
        for (char ch : lower.toCharArray()) {
            result.append(switch (ch) {
                case 'ə' -> "a";
                case 'ı' -> "i";
                case 'ö' -> "o";
                case 'ü' -> "u";
                case 'ş' -> "sh";
                case 'ç' -> "ch";
                case 'ğ' -> "gh";
                case 'x' -> "kh";
                case 'q' -> "g";
                case 'c' -> "j";
                default -> String.valueOf(ch);
            });
        }
        return fold(result.toString());
    }
}
