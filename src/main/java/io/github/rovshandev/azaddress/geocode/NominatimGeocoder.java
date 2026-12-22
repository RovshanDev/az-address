package io.github.rovshandev.azaddress.geocode;

import io.github.rovshandev.azaddress.model.Address;
import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Optional;
import java.util.concurrent.Semaphore;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Geocoder that asks Nominatim, the search service of OpenStreetMap.
 *
 * <p>The public server allows at most one request per second and requires a User-Agent that names your
 * application. This class keeps both rules: calls from many threads wait in a fair queue (a
 * {@link Semaphore}) and are at least {@code minInterval} apart. Put a {@link CachingGeocoder} around it,
 * because repeating the same question is also against the rules.
 *
 * <p>The apartment number is never sent: it does not change the point on the map.
 */
public final class NominatimGeocoder implements Geocoder {

    public static final URI PUBLIC_SERVER = URI.create("https://nominatim.openstreetmap.org");
    public static final Duration PUBLIC_SERVER_INTERVAL = Duration.ofSeconds(1);

    private static final Duration TIMEOUT = Duration.ofSeconds(10);

    // The answer is a flat list of objects and we need two numbers, so the library stays free of a JSON dependency.
    private static final Pattern LAT = Pattern.compile("\"lat\"\\s*:\\s*\"?(-?\\d+(?:\\.\\d+)?)\"?");
    private static final Pattern LON = Pattern.compile("\"lon\"\\s*:\\s*\"?(-?\\d+(?:\\.\\d+)?)\"?");

    private final HttpClient http;
    private final URI server;
    private final String userAgent;
    private final long minIntervalNanos;

    private final Semaphore turn = new Semaphore(1, true);
    private boolean calledBefore;       // guarded by turn
    private long lastCallNanos;         // guarded by turn

    /** Uses the public server. Example user agent: {@code "my-shop/1.0 (admin@example.az)"}. */
    public NominatimGeocoder(String userAgent) {
        this(PUBLIC_SERVER, userAgent, PUBLIC_SERVER_INTERVAL);
    }

    /** For your own Nominatim server (another address, another allowed speed) and for tests. */
    public NominatimGeocoder(URI server, String userAgent, Duration minInterval) {
        if (userAgent == null || userAgent.isBlank()) {
            throw new IllegalArgumentException("Nominatim requires a User-Agent that identifies your application");
        }
        this.server = server;
        this.userAgent = userAgent;
        this.minIntervalNanos = minInterval.toNanos();
        this.http = HttpClient.newBuilder().connectTimeout(TIMEOUT).build();
    }

    @Override
    public Optional<GeoPoint> geocode(Address address) {
        URI uri = URI.create(server + "/search?format=jsonv2&limit=1&countrycodes=az&q="
                + URLEncoder.encode(query(address), StandardCharsets.UTF_8));
        HttpRequest request = HttpRequest.newBuilder(uri)
                .timeout(TIMEOUT)
                .header("User-Agent", userAgent)
                .header("Accept-Language", "az")
                .build();
        HttpResponse<String> response = sendInTurn(request);
        if (response.statusCode() != 200) {
            throw new GeocodingException("Nominatim answered HTTP " + response.statusCode());
        }
        return firstPoint(response.body());
    }

    /** "Nizami 96, Nəsimi, Bakı". */
    static String query(Address address) {
        String street = address.building() == null ? address.street() : address.street() + " " + address.building();
        return Stream.of(street, address.district(), address.city())
                .filter(part -> part != null && !part.isBlank())
                .distinct()
                .collect(Collectors.joining(", "));
    }

    static Optional<GeoPoint> firstPoint(String json) {
        Matcher lat = LAT.matcher(json);
        Matcher lon = LON.matcher(json);
        if (lat.find() && lon.find()) {
            return Optional.of(new GeoPoint(Double.parseDouble(lat.group(1)), Double.parseDouble(lon.group(1))));
        }
        if (json.strip().equals("[]")) {
            return Optional.empty();
        }
        throw new GeocodingException("Unexpected answer from Nominatim");
    }

    private HttpResponse<String> sendInTurn(HttpRequest request) {
        try {
            turn.acquire();
            try {
                if (calledBefore) {
                    long wait = lastCallNanos + minIntervalNanos - System.nanoTime();
                    if (wait > 0) {
                        Thread.sleep(Duration.ofNanos(wait));
                    }
                }
                calledBefore = true;
                lastCallNanos = System.nanoTime();
                return http.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            } finally {
                turn.release();
            }
        } catch (IOException e) {
            throw new GeocodingException("Nominatim is not reachable", e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new GeocodingException("Interrupted while waiting for Nominatim", e);
        }
    }
}
