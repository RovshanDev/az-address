package io.github.rovshandev.azaddress.parser;

import io.github.rovshandev.azaddress.model.Address;
import io.github.rovshandev.azaddress.normalize.AzText;
import io.github.rovshandev.azaddress.normalize.Gazetteer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * Splits a free-form Azerbaijani address into city, district, street, building and apartment.
 *
 * <p>Works with marker words ("rayonu", "r-nu", "küç.", "mənzil", "m." ...) and a dictionary of known
 * place names. Thread-safe: the parser keeps no state between calls.
 */
public final class AddressParser {

    /** Which part of the address a group of words describes. */
    private enum Role { CITY, DISTRICT, STREET }

    /** Words written after (or before) a name. Keys are folded: "küç." is stored as "kuc.". */
    private static final Map<String, Role> NAME_MARKERS = Map.ofEntries(
            Map.entry("s.", Role.CITY), Map.entry("seher", Role.CITY), Map.entry("seheri", Role.CITY),
            Map.entry("r.", Role.DISTRICT), Map.entry("r-n", Role.DISTRICT), Map.entry("r-nu", Role.DISTRICT),
            Map.entry("ray.", Role.DISTRICT), Map.entry("rayon", Role.DISTRICT), Map.entry("rayonu", Role.DISTRICT),
            Map.entry("k.", Role.STREET), Map.entry("kuc", Role.STREET), Map.entry("kuc.", Role.STREET),
            Map.entry("kuce", Role.STREET), Map.entry("kucesi", Role.STREET),
            Map.entry("pr", Role.STREET), Map.entry("pr.", Role.STREET), Map.entry("prospekt", Role.STREET), Map.entry("prospekti", Role.STREET),
            // English
            Map.entry("city", Role.CITY),
            Map.entry("district", Role.DISTRICT), Map.entry("dist.", Role.DISTRICT),
            Map.entry("street", Role.STREET), Map.entry("str.", Role.STREET), Map.entry("st", Role.STREET),
            Map.entry("st.", Role.STREET), Map.entry("avenue", Role.STREET), Map.entry("ave", Role.STREET),
            Map.entry("ave.", Role.STREET));

    /** Words written before a number. */
    private static final Set<String> BUILDING_MARKERS = Set.of("ev", "bina", "house", "building");
    private static final Set<String> APARTMENT_MARKERS = Set.of(
            "m", "m.", "menzil", "men.", "kv", "kv.", "apt", "apt.", "apartment", "flat");

    /** House or apartment number: "96", "96a", "12/4". */
    private static final Pattern NUMBER = Pattern.compile("\\d+\\p{L}?(/\\d+)?");

    /** "m.12" -> "m. 12": a marker glued to a number. */
    private static final Pattern GLUED_MARKER = Pattern.compile("([\\p{L}-]+\\.)(\\d)");

    private static final Locale AZ = Locale.forLanguageTag("az");

    private final Gazetteer gazetteer;

    /** Default parser with the built-in dictionary of Azerbaijani cities, Bakı districts and rayons. */
    public AddressParser() {
        this(new Gazetteer());
    }

    /** @param gazetteer dictionary of known cities, districts and rayons */
    public AddressParser(Gazetteer gazetteer) {
        this.gazetteer = gazetteer;
    }

    /** Returns the parsed address, or an empty Optional if city or street cannot be found. */
    public Optional<Address> parse(String raw) {
        if (raw == null || raw.isBlank()) {
            return Optional.empty();
        }
        List<String> tokens = tokenize(raw);
        Draft draft = new Draft();

        for (int i = 0; i < tokens.size(); i++) {
            String token = tokens.get(i);
            String key = AzText.fold(token);

            if (token.equals(",")) {
                flush(draft, false);
            } else if (NAME_MARKERS.containsKey(key)) {
                Role role = NAME_MARKERS.get(key);
                if (draft.pending.isEmpty()) {
                    draft.expected = role;           // "küç. Nizami": the name comes after the marker
                } else {
                    assign(draft, role, draft.pending); // "Nizami küç.": the name came before the marker
                    draft.pending.clear();
                }
            } else if (BUILDING_MARKERS.contains(key) || APARTMENT_MARKERS.contains(key)) {
                flush(draft, true);
                if (i + 1 < tokens.size() && NUMBER.matcher(tokens.get(i + 1)).matches()) {
                    String value = tokens.get(++i).toUpperCase(AZ);
                    if (BUILDING_MARKERS.contains(key)) {
                        draft.building = value;
                    } else {
                        draft.apartment = value;
                    }
                }
            } else if (NUMBER.matcher(token).matches() && !startsStreetName(draft, tokens, i)) {
                flush(draft, true);
                String value = token.toUpperCase(AZ);
                if (draft.building == null) {
                    draft.building = value;
                } else if (draft.apartment == null) {
                    draft.apartment = value;
                }
            } else {
                draft.pending.add(token);
            }
        }
        flush(draft, false);

        if (draft.city == null) {
            draft.city = draft.impliedCity;     // "Xətai" -> Bakı, "Ağcabədi rayonu" -> Ağcabədi
        }
        if (draft.city == null || draft.street == null) {
            return Optional.empty();
        }
        return Optional.of(new Address(draft.city, draft.district, draft.street, draft.building, draft.apartment));
    }

    /**
     * Same as {@link #parse}, for callers that treat a bad address as an error.
     *
     * @throws InvalidAddressException if city or street cannot be found
     */
    public Address parseOrThrow(String raw) {
        return parse(raw).orElseThrow(() -> new InvalidAddressException(raw));
    }

    /** Lower-cases, separates commas and glued markers, splits on spaces. */
    private static List<String> tokenize(String raw) {
        String text = AzText.clean(raw).replace(",", " , ");
        text = GLUED_MARKER.matcher(text).replaceAll("$1 $2");
        return Arrays.stream(text.split(" "))
                .filter(token -> !token.isEmpty())
                .toList();
    }

    /** "28 May 15" or "Bakı 28 May 15": a number followed by a word, before any street, is part of a street name. */
    private boolean startsStreetName(Draft draft, List<String> tokens, int i) {
        boolean onlyCityBefore = draft.pending.size() == 1 && gazetteer.city(draft.pending.getFirst()).isPresent();
        if (!(draft.pending.isEmpty() || onlyCityBefore) || draft.street != null || i + 1 >= tokens.size()) {
            return false;
        }
        String next = tokens.get(i + 1);
        String nextKey = AzText.fold(next);
        return !next.equals(",")
                && !NUMBER.matcher(next).matches()
                && !NAME_MARKERS.containsKey(nextKey)
                && !BUILDING_MARKERS.contains(nextKey)
                && !APARTMENT_MARKERS.contains(nextKey);
    }

    /**
     * Assigns words collected so far. A preceding marker ("küç. Nizami") decides the role; otherwise
     * the dictionary does. {@code beforeNumber} means a house number follows, so unknown words are a street.
     */
    private void flush(Draft draft, boolean beforeNumber) {
        if (draft.pending.isEmpty()) {
            return;
        }
        if (draft.expected != null) {
            assign(draft, draft.expected, draft.pending);
            draft.expected = null;
        } else if (!assignKnownPlace(draft, String.join(" ", draft.pending), beforeNumber)) {
            List<String> unknown = new ArrayList<>();
            for (String word : draft.pending) {
                if (draft.pending.size() == 1 || !assignKnownPlace(draft, word, beforeNumber)) {
                    unknown.add(word);
                }
            }
            if (!unknown.isEmpty() && draft.street == null) {
                draft.street = titleCase(String.join(" ", unknown));
            }
        }
        draft.pending.clear();
    }

    /**
     * Tries the dictionary: city, then city district, then rayon. Districts and rayons are skipped
     * when a house number follows ("Nizami 96", "Babək 12" are streets).
     */
    private boolean assignKnownPlace(Draft draft, String name, boolean beforeNumber) {
        Optional<String> city = gazetteer.city(name);
        if (city.isPresent() && draft.city == null) {
            draft.city = city.get();
            return true;
        }
        if (beforeNumber) {
            return false;
        }
        Optional<String> district = gazetteer.district(name);
        if (district.isPresent() && draft.district == null) {
            draft.district = district.get();
            draft.impliedCity = gazetteer.cityOfDistricts().orElse(null);
            return true;
        }
        Optional<String> region = gazetteer.region(name);
        if (region.isPresent() && draft.city == null) {
            draft.city = region.get();          // a rayon name on its own is the town, e.g. "Ağcabədi"
            return true;
        }
        return false;
    }

    private void assign(Draft draft, Role role, List<String> words) {
        String name = String.join(" ", words);
        switch (role) {
            case CITY -> draft.city = gazetteer.city(name)
                    .or(() -> gazetteer.region(name))
                    .orElse(titleCase(name));
            case DISTRICT -> {
                Optional<String> cityDistrict = gazetteer.district(name);
                Optional<String> region = gazetteer.region(name);
                if (cityDistrict.isPresent()) {
                    draft.district = cityDistrict.get();
                    draft.impliedCity = gazetteer.cityOfDistricts().orElse(null);
                } else if (region.isPresent()) {
                    draft.district = region.get();
                    draft.impliedCity = region.get();
                } else {
                    draft.district = titleCase(name);
                }
            }
            case STREET -> draft.street = titleCase(String.join(" ", withoutLeadingPlaces(draft, words)));
        }
    }

    /**
     * No commas: "bakı xətai babək pr" is a city, a district and only then the street. Leading words are taken
     * as places while at least one word is left for the street, and only when the first one is a city.
     */
    private List<String> withoutLeadingPlaces(Draft draft, List<String> words) {
        if (words.size() < 2 || draft.city != null) {
            return words;
        }
        Optional<String> city = gazetteer.city(words.getFirst());
        if (city.isEmpty()) {
            return words;
        }
        draft.city = city.get();
        List<String> rest = words.subList(1, words.size());
        boolean districtsKnown = gazetteer.cityOfDistricts().equals(city);
        if (rest.size() < 2 || draft.district != null || !districtsKnown || isPersonName(rest)) {
            return rest;
        }
        Optional<String> district = gazetteer.district(rest.getFirst());
        if (district.isEmpty()) {
            return rest;
        }
        draft.district = district.get();
        return rest.subList(1, rest.size());
    }

    /** "Nizami Gəncəvi" is the poet, not the Nizami district followed by a street. */
    private static boolean isPersonName(List<String> words) {
        return AzText.fold(words.get(0)).equals("nizami") && AzText.fold(words.get(1)).equals("gencevi");
    }

    /** "28 may" -> "28 May", "nizami" -> "Nizami". */
    private static String titleCase(String text) {
        return Arrays.stream(text.split(" "))
                .map(word -> word.substring(0, 1).toUpperCase(AZ) + word.substring(1))
                .collect(Collectors.joining(" "));
    }

    /** Mutable working state of one parse call. Lives only inside parse(), so the parser stays thread-safe. */
    private static final class Draft {
        String city;
        String district;
        String street;
        String building;
        String apartment;
        String impliedCity;
        Role expected;
        final List<String> pending = new ArrayList<>();
    }
}
