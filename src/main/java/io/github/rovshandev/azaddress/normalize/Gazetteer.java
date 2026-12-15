package io.github.rovshandev.azaddress.normalize;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Dictionary of known place names. Finds the official spelling for any common way of writing it. */
public final class Gazetteer {

    private static final List<String> CITIES = List.of(
            "Bakı", "Sumqayıt", "Gəncə", "Mingəçevir", "Şirvan", "Lənkəran",
            "Naxçıvan", "Şəki", "Yevlax", "Xankəndi", "Şuşa");

    private static final List<String> BAKU_DISTRICTS = List.of(
            "Binəqədi", "Qaradağ", "Xətai", "Xəzər", "Nərimanov", "Nəsimi",
            "Nizami", "Pirallahı", "Sabunçu", "Səbail", "Suraxanı", "Yasamal");

    private final Map<String, String> citiesByKey;
    private final Map<String, String> districtsByKey;

    /** Uses the built-in list of cities and Baku districts. */
    public Gazetteer() {
        this(CITIES, BAKU_DISTRICTS);
    }

    /** Uses custom lists, e.g. in tests or for other regions. */
    public Gazetteer(Collection<String> cities, Collection<String> districts) {
        this.citiesByKey = index(cities);
        this.districtsByKey = index(districts);
    }

    /** "baki", "BAKI", "Bakı" -> Optional["Bakı"]; unknown names -> Optional.empty(). */
    public Optional<String> city(String raw) {
        return Optional.ofNullable(citiesByKey.get(AzText.fold(raw)));
    }

    /** "xetai", "Xətai" -> Optional["Xətai"]; unknown names -> Optional.empty(). */
    public Optional<String> district(String raw) {
        return Optional.ofNullable(districtsByKey.get(AzText.fold(raw)));
    }

    private static Map<String, String> index(Collection<String> names) {
        return names.stream().collect(Collectors.toUnmodifiableMap(AzText::fold, Function.identity()));
    }
}
