package io.github.rovshandev.azaddress.geocode;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sun.net.httpserver.HttpServer;
import io.github.rovshandev.azaddress.model.Address;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** No test here talks to the real Nominatim: a small local server plays it. */
class GeocoderTest {

    private static final Address NIZAMI_96 = new Address("Bakı", "Nəsimi", "Nizami", "96", "12");

    /** Shape of a Nominatim "jsonv2" answer. */
    private static final String FOUND = """
            [{"place_id":1,"osm_type":"way","lat":"40.3755","lon":"49.8451","category":"building",
              "display_name":"96, Nizami küçəsi, Bakı","boundingbox":["40.1","40.2","49.1","49.2"]}]""";

    private HttpServer server;
    private volatile int status = 200;
    private volatile String body = FOUND;
    private final List<String> queries = new CopyOnWriteArrayList<>();
    private final List<String> userAgents = new CopyOnWriteArrayList<>();
    private final List<Long> arrivals = new CopyOnWriteArrayList<>();

    @BeforeEach
    void startServer() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/search", exchange -> {
            arrivals.add(System.nanoTime());
            queries.add(URLDecoder.decode(exchange.getRequestURI().getRawQuery(), StandardCharsets.UTF_8));
            userAgents.add(exchange.getRequestHeaders().getFirst("User-Agent"));
            byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(status, bytes.length);
            exchange.getResponseBody().write(bytes);
            exchange.close();
        });
        server.start();
    }

    @AfterEach
    void stopServer() {
        server.stop(0);
    }

    private NominatimGeocoder geocoder(Duration interval) {
        URI uri = URI.create("http://127.0.0.1:" + server.getAddress().getPort());
        return new NominatimGeocoder(uri, "az-address-test/1.0", interval);
    }

    @Test
    void readsThePointAndNeverSendsTheApartment() {
        assertThat(geocoder(Duration.ZERO).geocode(NIZAMI_96)).contains(new GeoPoint(40.3755, 49.8451));

        assertThat(userAgents).containsExactly("az-address-test/1.0");
        assertThat(queries.getFirst()).contains("q=Nizami 96, Nəsimi, Bakı").contains("countrycodes=az")
                .doesNotContain("12");
    }

    @Test
    void unknownAddressIsEmptyButAFailureIsAnException() {
        body = "[]";
        assertThat(geocoder(Duration.ZERO).geocode(NIZAMI_96)).isEmpty();

        status = 503;
        assertThatThrownBy(() -> geocoder(Duration.ZERO).geocode(NIZAMI_96))
                .isInstanceOf(GeocodingException.class).hasMessageContaining("503");

        status = 200;
        body = "<html>Access blocked</html>";
        assertThatThrownBy(() -> geocoder(Duration.ZERO).geocode(NIZAMI_96)).isInstanceOf(GeocodingException.class);

        server.stop(0);
        assertThatThrownBy(() -> geocoder(Duration.ZERO).geocode(NIZAMI_96)).isInstanceOf(GeocodingException.class);
    }

    @Test
    void callsFromManyThreadsAreKeptApart() throws Exception {
        NominatimGeocoder geocoder = geocoder(Duration.ofMillis(150));
        try (ExecutorService pool = Executors.newFixedThreadPool(4)) {
            List<Future<?>> calls = new ArrayList<>();
            for (int i = 0; i < 4; i++) {
                calls.add(pool.submit(() -> geocoder.geocode(NIZAMI_96)));
            }
            for (Future<?> call : calls) {
                call.get();
            }
        }
        assertThat(arrivals).hasSize(4);
        // 3 gaps of 150 ms. A little less is allowed, because arrival is measured on the server side.
        assertThat(Duration.ofNanos(arrivals.getLast() - arrivals.getFirst())).isGreaterThan(Duration.ofMillis(400));
    }

    @Test
    void cacheAsksOncePerBuildingAndRemembersNotFound() {
        AtomicInteger asked = new AtomicInteger();
        Geocoder cached = new CachingGeocoder(address -> {
            asked.incrementAndGet();
            return Optional.empty();
        }, 100);

        cached.geocode(NIZAMI_96);
        cached.geocode(NIZAMI_96);
        cached.geocode(new Address("Bakı", "Nəsimi", "Nizami", "96", "40"));
        assertThat(asked).hasValue(1);

        cached.geocode(new Address("Bakı", "Nəsimi", "Nizami", "98", null));
        assertThat(asked).hasValue(2);
    }

    @Test
    void cacheForgetsTheLeastRecentlyUsedAndDoesNotKeepErrors() {
        List<String> asked = new ArrayList<>();
        Geocoder cached = new CachingGeocoder(address -> {
            asked.add(address.building());
            if (address.building().equals("0")) {
                throw new GeocodingException("down");
            }
            return Optional.of(new GeoPoint(40, 49));
        }, 2);

        cached.geocode(building("1"));
        cached.geocode(building("2"));
        cached.geocode(building("1"));      // 1 is now fresher than 2
        cached.geocode(building("3"));      // pushes 2 out
        cached.geocode(building("1"));
        cached.geocode(building("2"));
        assertThat(asked).containsExactly("1", "2", "3", "2");

        assertThatThrownBy(() -> cached.geocode(building("0"))).isInstanceOf(GeocodingException.class);
        assertThatThrownBy(() -> cached.geocode(building("0"))).isInstanceOf(GeocodingException.class);
        assertThat(asked).containsExactly("1", "2", "3", "2", "0", "0");
    }

    @Test
    void refusesImpossibleValues() {
        assertThatThrownBy(() -> new GeoPoint(91, 0)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new GeoPoint(0, Double.NaN)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new NominatimGeocoder(" ")).isInstanceOf(IllegalArgumentException.class);
    }

    private static Address building(String number) {
        return new Address("Bakı", null, "Nizami", number, null);
    }
}
