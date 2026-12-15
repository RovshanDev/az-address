package io.github.rovshandev.azaddress.normalize;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Dictionary of known place names. Finds the official spelling for any common way of writing it.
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

    private final Map<String, String> citiesByKey;
    private final Map<String, String> districtsByKey;
    private final Map<String, String> regionsByKey;
    private final String cityOfDistricts;

    /** Uses the built-in lists: cities, Bakı districts and rayons. */
    public Gazetteer() {
        this(CITIES, BAKU_DISTRICTS, REGIONS, "Bakı");
    }

    /** Uses custom lists, e.g. in tests. Custom districts imply no city and there are no rayons. */
    public Gazetteer(Collection<String> cities, Collection<String> districts) {
        this(cities, districts, List.of(), null);
    }

    private Gazetteer(Collection<String> cities, Collection<String> districts,
                      Collection<String> regions, String cityOfDistricts) {
        this.citiesByKey = index(cities);
        this.districtsByKey = index(districts);
        this.regionsByKey = index(regions);
        this.cityOfDistricts = cityOfDistricts;
    }

    /** "baki", "BAKI", "Bakı" -> Optional["Bakı"]; unknown names -> Optional.empty(). */
    public Optional<String> city(String raw) {
        return Optional.ofNullable(citiesByKey.get(AzText.fold(raw)));
    }

    /** A district of the city, e.g. "xetai" -> Optional["Xətai"]. */
    public Optional<String> district(String raw) {
        return Optional.ofNullable(districtsByKey.get(AzText.fold(raw)));
    }

    /** A rayon of Azerbaijan, e.g. "agcabedi" -> Optional["Ağcabədi"]. */
    public Optional<String> region(String raw) {
        return Optional.ofNullable(regionsByKey.get(AzText.fold(raw)));
    }

    /** The city that the districts belong to: "Bakı" for the built-in data, empty for custom lists. */
    public Optional<String> cityOfDistricts() {
        return Optional.ofNullable(cityOfDistricts);
    }

    private static Map<String, String> index(Collection<String> names) {
        return names.stream().collect(Collectors.toUnmodifiableMap(AzText::fold, Function.identity()));
    }
}
