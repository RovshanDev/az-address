package io.github.rovshandev.azaddress.normalize;

import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Dictionary of known place names. Finds the official spelling for any common way of writing it.
 *
 * <p>Lookup is exact after folding ("Bakı" = "baki"), and also accepts the common English spelling
 * ("Baku", "Khatai", "Ganja", "Gabala"). If nothing matches, one typo is tolerated in
 * names of 5+ letters ("agcebedi" -> "Ağcabədi"), but only when exactly one name is that close.
 *
 * <p>Built-in data: the 11 cities of republican status, the 12 districts of Bakı and the 67 rayons
 * of Azerbaijan (60 + 7 in Nakhchivan), as listed in "Administrative divisions of Azerbaijan" (Wikipedia).
 */
public final class Gazetteer {

    private static final List<String> CITIES = List.of(
            "Bakı", "Gəncə", "Sumqayıt", "Mingəçevir", "Şirvan", "Lənkəran",
            "Naftalan", "Şəki", "Yevlax", "Xankəndi", "Naxçıvan");

    private static final List<String> BAKU_DISTRICTS = List.of(
            "Binəqədi", "Qaradağ", "Xətai", "Xəzər", "Nərimanov", "Nəsimi",
            "Nizami", "Pirallahı", "Sabunçu", "Səbail", "Suraxanı", "Yasamal");

    private static final List<String> REGIONS = List.of(
            "Abşeron", "Ağcabədi", "Ağdam", "Ağdaş", "Ağdərə", "Ağstafa", "Ağsu", "Astara",
            "Balakən", "Bərdə", "Beyləqan", "Biləsuvar", "Cəbrayıl", "Cəlilabad", "Daşkəsən",
            "Füzuli", "Gədəbəy", "Goranboy", "Göyçay", "Göygöl", "Hacıqabul", "İmişli", "İsmayıllı",
            "Kəlbəcər", "Kürdəmir", "Laçın", "Lənkəran", "Lerik", "Masallı", "Neftçala", "Oğuz",
            "Qax", "Qazax", "Qəbələ", "Qobustan", "Quba", "Qubadlı", "Qusar", "Saatlı", "Sabirabad",
            "Salyan", "Samux", "Siyəzən", "Şabran", "Şamaxı", "Şəki", "Şəmkir", "Şuşa", "Tərtər",
            "Tovuz", "Ucar", "Xaçmaz", "Xızı", "Xocalı", "Xocavənd", "Yardımlı", "Yevlax",
            "Zaqatala", "Zəngilan", "Zərdab",
            // Nakhchivan Autonomous Republic
            "Babək", "Culfa", "Kəngərli", "Ordubad", "Sədərək", "Şahbuz", "Şərur");

    /** English names that do not follow the letter-by-letter rules of {@link AzText#englishKey}. */
    private static final Map<String, String> ENGLISH_CITY_EXCEPTIONS = Map.of("baku", "Bakı");

    private final Names cities;
    private final Names districts;
    private final Names regions;
    private final String cityOfDistricts;

    /** Uses the built-in lists: cities, Bakı districts and rayons. */
    public Gazetteer() {
        this(CITIES, BAKU_DISTRICTS, REGIONS, "Bakı", ENGLISH_CITY_EXCEPTIONS);
    }

    /** Uses custom lists, e.g. in tests. Custom districts imply no city and there are no rayons. */
    public Gazetteer(Collection<String> cities, Collection<String> districts) {
        this(cities, districts, List.of(), null, Map.of());
    }

    private Gazetteer(Collection<String> cities, Collection<String> districts,
                      Collection<String> regions, String cityOfDistricts,
                      Map<String, String> englishCityExceptions) {
        this.cities = new Names(cities, englishCityExceptions);
        this.districts = new Names(districts, Map.of());
        this.regions = new Names(regions, Map.of());
        this.cityOfDistricts = cityOfDistricts;
    }

    /** "baki", "BAKI", "Bakı" -> Optional["Bakı"]; unknown names -> Optional.empty(). */
    public Optional<String> city(String raw) {
        return cities.find(raw);
    }

    /** A district of the city, e.g. "xetai" -> Optional["Xətai"]. */
    public Optional<String> district(String raw) {
        return districts.find(raw);
    }

    /** A rayon of Azerbaijan, e.g. "agcabedi" -> Optional["Ağcabədi"]. */
    public Optional<String> region(String raw) {
        return regions.find(raw);
    }

    /** The city that the districts belong to: "Bakı" for the built-in data, empty for custom lists. */
    public Optional<String> cityOfDistricts() {
        return Optional.ofNullable(cityOfDistricts);
    }

    /** Names this long or longer may contain one typo. Shorter names must match exactly. */
    private static final int MIN_LENGTH_FOR_TYPO = 5;

    /** One list of names, searchable by Azerbaijani spelling, English spelling or with one typo. */
    private static final class Names {
        private final Map<String, String> byAzKey;
        private final Map<String, String> byEnglishKey;

        Names(Collection<String> names, Map<String, String> englishExceptions) {
            this.byAzKey = names.stream()
                    .collect(Collectors.toUnmodifiableMap(AzText::fold, Function.identity()));
            Map<String, String> english = new HashMap<>();
            for (String name : names) {
                english.putIfAbsent(AzText.englishKey(name), name);
            }
            english.putAll(englishExceptions);
            this.byEnglishKey = Map.copyOf(english);
        }

        Optional<String> find(String raw) {
            String key = AzText.fold(raw);
            String exact = byAzKey.getOrDefault(key, byEnglishKey.get(key));
            if (exact != null) {
                return Optional.of(exact);
            }
            if (key.length() < MIN_LENGTH_FOR_TYPO) {
                return Optional.empty();
            }
            Set<String> close = new HashSet<>();
            addOneTypoAway(byAzKey, key, close);
            addOneTypoAway(byEnglishKey, key, close);
            return close.size() == 1 ? Optional.of(close.iterator().next()) : Optional.empty();
        }

        private static void addOneTypoAway(Map<String, String> namesByKey, String key, Set<String> result) {
            namesByKey.forEach((candidate, name) -> {
                if (Math.abs(candidate.length() - key.length()) <= 1 && Levenshtein.distance(key, candidate) == 1) {
                    result.add(name);
                }
            });
        }
    }
}
