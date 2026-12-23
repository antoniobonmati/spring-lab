package springlab.thefilterchainstepbystep;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import java.util.UUID;
import java.util.Base64;
import java.security.Principal;
import java.nio.charset.StandardCharsets;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.intercept.AuthorizationFilter;
import org.springframework.web.filter.OncePerRequestFilter;

/** Proves what the lesson's "In depth" says. */
class InDepthTest {

    @Configuration
    static class OnlyTheApi {

        @Bean
        SecurityFilterChain api(HttpSecurity http) {
            http.securityMatcher("/orders/**");
            http.authorizeHttpRequests(requests -> requests.anyRequest().denyAll());
            return http.build();
        }
    }

    @Test
    void aRequestThatNoChainMatchesIsNotProtectedAtAll() throws Exception {
        try (var app = start(OnlyTheApi.class)) {
            assertThat(status(app, "/orders")).isEqualTo(403);
            assertThat(status(app, "/products")).isEqualTo(200);
        }
    }

    @Configuration
    static class OpenThenClosed {

        @Bean
        @Order(1)
        SecurityFilterChain open(HttpSecurity http) {
            http.securityMatcher("/products");
            http.authorizeHttpRequests(requests -> requests.anyRequest().permitAll());
            return http.build();
        }

        @Bean
        @Order(2)
        SecurityFilterChain closed(HttpSecurity http) {
            http.authorizeHttpRequests(requests -> requests.anyRequest().denyAll());
            return http.build();
        }
    }

    @Test
    void onlyTheFirstChainThatMatchesIsRun() throws Exception {
        try (var app = start(OpenThenClosed.class)) {
            assertThat(status(app, "/products")).isEqualTo(200); // the second chain never sees it
            assertThat(status(app, "/orders")).isEqualTo(403);
        }
    }

    static final AtomicInteger PLAIN = new AtomicInteger();
    static final AtomicInteger ONCE = new AtomicInteger();

    @Configuration
    static class OwnFilters {

        @Bean
        Filter plain() {
            return (request, response, chain) -> {
                PLAIN.incrementAndGet();
                chain.doFilter(request, response);
            };
        }

        @Bean
        OncePerRequestFilter once() {
            return new OncePerRequestFilter() {
                @Override
                protected void doFilterInternal(
                        HttpServletRequest request, HttpServletResponse response, FilterChain chain)
                        throws IOException, ServletException {
                    ONCE.incrementAndGet();
                    chain.doFilter(request, response);
                }
            };
        }

        @Bean
        SecurityFilterChain rules(HttpSecurity http, Filter plain, OncePerRequestFilter once) {
            http.authorizeHttpRequests(requests -> requests.anyRequest().permitAll());
            http.addFilterAfter(plain, AuthorizationFilter.class);
            http.addFilterAfter(once, AuthorizationFilter.class);
            return http.build();
        }
    }

    @Test
    void aFilterBeanThatIsAlsoInTheChainRunsTwiceUnlessItGuardsItself() throws Exception {
        try (var app = start(OwnFilters.class)) {
            PLAIN.set(0);
            ONCE.set(0);
            assertThat(status(app, "/products")).isEqualTo(200);
            // Boot registers every Filter bean with the servlet container as well.
            assertThat(PLAIN).hasValue(2);
            assertThat(ONCE).hasValue(1);
        }
    }

    @Configuration
    static class NotTwice {

        @Bean
        FilterRegistrationBean<Filter> notForTheContainer(Filter plain) {
            var registration = new FilterRegistrationBean<>(plain);
            registration.setEnabled(false);
            return registration;
        }
    }

    @Test
    void aDisabledRegistrationLeavesTheFilterInTheChainOnly() throws Exception {
        try (var app = new SpringApplicationBuilder(
                        App.class, OwnFilters.class, NotTwice.class, ShopController.class)
                .run("--server.address=127.0.0.1", "--server.port=0")) {
            PLAIN.set(0);
            assertThat(status(app, "/products")).isEqualTo(200);
            assertThat(PLAIN).hasValue(1);
        }
    }

    @RestController
    static class Who {

        @GetMapping("/products")
        String who(Principal user) {
            return user == null ? "nobody" : user.getName();
        }
    }

    @Test
    void aPasswordSentToAnOpenAddressSaysWhoIsThere() throws Exception {
        String password = UUID.randomUUID().toString();
        try (var app = new SpringApplicationBuilder(App.class, SecurityRules.class, Who.class)
                        .run("--server.address=127.0.0.1", "--server.port=0", "--app.password=" + password);
                var http = HttpClient.newHttpClient()) {
            var request = HttpRequest.newBuilder(URI.create("http://127.0.0.1:"
                            + app.getEnvironment().getProperty("local.server.port") + "/products"))
                    .header("Authorization", "Basic " + Base64.getEncoder()
                            .encodeToString(("ana:" + password).getBytes(StandardCharsets.UTF_8)))
                    .build();
            assertThat(http.send(request, HttpResponse.BodyHandlers.ofString()).body()).isEqualTo("ana");
        }
    }

    private static ConfigurableApplicationContext start(Class<?> rules) {
        return new SpringApplicationBuilder(App.class, rules, ShopController.class)
                .run("--server.address=127.0.0.1", "--server.port=0");
    }

    private static int status(ConfigurableApplicationContext app, String path) throws Exception {
        try (var http = HttpClient.newHttpClient()) {
            var address = URI.create("http://127.0.0.1:" + app.getEnvironment().getProperty("local.server.port") + path);
            return http.send(HttpRequest.newBuilder(address).build(), HttpResponse.BodyHandlers.discarding())
                    .statusCode();
        }
    }
}
