package springlab.thefilterchainstepbystep;

import static org.assertj.core.api.Assertions.assertThat;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import org.springframework.boot.SpringBootVersion;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.security.web.FilterChainProxy;
import springlab.Recording;

/** Four requests to one application, and what each filter did with them. */
class TheFilterChainStepByStepTest {

    /** The status, how many of the chain's filters the request entered, and whether it got through. */
    record Run(int status, int reached, boolean controller) {}

    private static final Pattern INVOKING = Pattern.compile("Invoking (\\w+) \\((\\d+)/(\\d+)\\)");

    @Test
    void recordsFourRequestsThroughTheChain() throws Exception {
        String password = UUID.randomUUID().toString(); // made for this run, written nowhere
        Map<String, Run> runs = new LinkedHashMap<>();
        List<String> filters;
        var log = (Logger) LoggerFactory.getLogger(FilterChainProxy.class);
        try (var app = new SpringApplicationBuilder(App.class, SecurityRules.class, ShopController.class)
                        .run("--server.address=127.0.0.1", "--server.port=0", "--app.password=" + password);
                var http = HttpClient.newHttpClient()) {
            var chains = app.getBean(FilterChainProxy.class).getFilterChains();
            assertThat(chains).hasSize(1);
            filters = chains.getFirst().getFilters().stream()
                    .map(filter -> filter.getClass().getSimpleName())
                    .toList();
            String base = "http://127.0.0.1:" + app.getEnvironment().getProperty("local.server.port");
            log.setLevel(Level.TRACE); // what logging.level.org.springframework.security=TRACE shows
            runs.put("noPassword", send(http, log, base + "/products", null, filters));
            runs.put("wrongPassword", send(http, log, base + "/products", "not-" + password, filters));
            runs.put("rightPassword", send(http, log, base + "/products", password, filters));
            runs.put("closed", send(http, log, base + "/orders", null, filters));
        } finally {
            log.setLevel(null);
        }

        int all = filters.size();
        assertThat(runs.get("noPassword")).isEqualTo(new Run(200, all, true));
        assertThat(runs.get("rightPassword")).isEqualTo(new Run(200, all, true));
        // Refused by the filter that reads the password, long before anything asks what is open.
        assertThat(runs.get("wrongPassword")).isEqualTo(
                new Run(401, filters.indexOf("BasicAuthenticationFilter") + 1, false));
        // Refused by the rules, which are the last filter.
        assertThat(filters.getLast()).isEqualTo("AuthorizationFilter");
        assertThat(runs.get("closed")).isEqualTo(new Run(401, all, false));
        assertThat(filters)
                .containsSubsequence(
                        "CsrfFilter",
                        "BasicAuthenticationFilter",
                        "AnonymousAuthenticationFilter",
                        "ExceptionTranslationFilter",
                        "AuthorizationFilter");

        Map<String, Object> recording = new LinkedHashMap<>();
        recording.put("springBoot", SpringBootVersion.getVersion());
        recording.put("filters", filters);
        recording.put("runs", runs);
        recording.put("rules", Recording.source(SecurityRules.class));
        recording.put("controller", Recording.source(ShopController.class));
        recording.put("twoChains", Recording.source(springlab.thefilterchainstepbystep.buildit.TwoChains.class));
        recording.put("account", Recording.source(springlab.thefilterchainstepbystep.buildit.AccountController.class));
        Recording.save("the-filter-chain-step-by-step", recording);
    }

    /** One request. Only its first pass counts: writing an error sends it through again. */
    private static Run send(HttpClient http, Logger log, String address, String password, List<String> filters)
            throws Exception {
        var request = HttpRequest.newBuilder(URI.create(address));
        if (password != null) {
            request.header("Authorization", "Basic " + Base64.getEncoder()
                    .encodeToString(("ana:" + password).getBytes(StandardCharsets.UTF_8)));
        }
        var seen = new ListAppender<ILoggingEvent>();
        seen.start();
        log.addAppender(seen);
        HttpResponse<String> response = http.send(request.build(), HttpResponse.BodyHandlers.ofString());
        log.detachAppender(seen);

        List<String> entered = new ArrayList<>();
        for (ILoggingEvent event : List.copyOf(seen.list)) {
            var line = INVOKING.matcher(event.getFormattedMessage());
            if (!line.find()) continue;
            int position = Integer.parseInt(line.group(2));
            if (position != entered.size() + 1) break; // the second pass starts again at 1
            assertThat(line.group(1)).isEqualTo(filters.get(position - 1));
            entered.add(line.group(1));
        }
        boolean controller = response.body().equals("tea") || response.body().equals("order 7");
        return new Run(response.statusCode(), entered.size(), controller);
    }
}
