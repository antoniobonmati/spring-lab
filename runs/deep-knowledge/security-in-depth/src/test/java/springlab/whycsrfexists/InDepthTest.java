package springlab.whycsrfexists;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.servlet.DispatcherType;
import jakarta.servlet.http.Cookie;
import java.net.URI;
import java.net.http.HttpRequest;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.CsrfConfigurer;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import springlab.securityindepth.Browser;

/** Proves what the lesson's "In depth" says. */
class InDepthTest {

    @RestController
    static class Careless {

        final AtomicInteger sent = new AtomicInteger();

        @GetMapping("/gift") // a GET that changes something
        String gift() {
            sent.incrementAndGet();
            return "sent";
        }
    }

    @Test
    void aGetIsNotChecked() throws Exception {
        try (var bank = new Bank(CookieBank.class, List.of(Account.class, Careless.class));
                var browser = new Browser()) {
            bank.signIn(browser);
            // An image on another page is enough to make a browser send this.
            assertThat(browser.get(bank.address + "/gift").body()).isEqualTo("sent");
        }
    }

    @Test
    void aRequestWithABearerTokenNeedsNoCsrfToken() throws Exception {
        try (var bank = new Bank(TokenBank.class);
                var browser = new Browser()) {
            var request = transfer(bank);
            bank.sign(request);
            assertThat(browser.send(request).statusCode()).isEqualTo(200);
        }
    }

    @Test
    void theSessionCookieSaysSameSiteOnlyIfYouAsk() throws Exception {
        try (var bank = new Bank(CookieBank.class);
                var browser = new Browser()) {
            assertThat(browser.get(bank.address + "/login").headers().allValues("Set-Cookie"))
                    .singleElement().asString()
                    .startsWith("JSESSIONID=")
                    .doesNotContain("SameSite");
        }
        try (var bank = new Bank(CookieBank.class, "--server.servlet.session.cookie.same-site=strict");
                var browser = new Browser()) {
            assertThat(browser.get(bank.address + "/login").headers().allValues("Set-Cookie"))
                    .singleElement().asString()
                    .contains("SameSite=Strict");
        }
    }

    @Configuration
    @Import(Users.class)
    static class ForAScript {

        @Bean
        SecurityFilterChain bank(HttpSecurity http) {
            http.authorizeHttpRequests(requests -> requests.anyRequest().authenticated());
            http.httpBasic(Customizer.withDefaults());
            http.csrf(CsrfConfigurer::spa);
            return http.build();
        }
    }

    @Test
    void forAScriptTheTokenTravelsInACookieThatItCanReadAndAHeader() throws Exception {
        try (var bank = new Bank(ForAScript.class);
                var browser = new Browser()) {
            var page = HttpRequest.newBuilder(URI.create(bank.address + "/balance"));
            bank.basic(page);
            String cookie = browser.send(page).headers().allValues("Set-Cookie").stream()
                    .filter(value -> value.startsWith("XSRF-TOKEN="))
                    .findFirst()
                    .orElseThrow();
            assertThat(cookie).doesNotContain("HttpOnly");
            String token = cookie.substring("XSRF-TOKEN=".length(), cookie.indexOf(';'));

            var without = transfer(bank);
            bank.basic(without);
            assertThat(browser.send(without).statusCode()).isNotEqualTo(200);
            var with = transfer(bank).header("X-XSRF-TOKEN", token);
            bank.basic(with);
            assertThat(browser.send(with).statusCode()).isEqualTo(200);
        }
    }

    @RestController
    static class OwnPage {

        @GetMapping("/form") // as the bank's own form would carry it
        String form(CsrfToken token) {
            return token.getToken();
        }
    }

    @Test
    void withProtectionOnEvenHttpBasicGetsASessionThatKeepsTheToken() throws Exception {
        try (var bank = new Bank(BasicBank.class, List.of(Account.class, OwnPage.class));
                var browser = new Browser();
                var another = new Browser()) {
            var page = HttpRequest.newBuilder(URI.create(bank.address + "/form"));
            bank.basic(page);
            var form = browser.send(page);
            assertThat(form.headers().allValues("Set-Cookie"))
                    .singleElement().asString().startsWith("JSESSIONID=");

            // The token is good only beside the cookie of the session that keeps it.
            var elsewhere = transfer(bank).header("X-CSRF-TOKEN", form.body());
            bank.basic(elsewhere);
            assertThat(another.send(elsewhere).statusCode()).isEqualTo(403);
            var here = transfer(bank).header("X-CSRF-TOKEN", form.body());
            bank.basic(here);
            assertThat(browser.send(here).statusCode()).isEqualTo(200);
        }
    }

    @Configuration
    static class TokenInACookie {

        @Bean
        SecurityFilterChain bank(HttpSecurity http) {
            http.authorizeHttpRequests(requests -> requests
                    .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
                    .anyRequest().authenticated());
            http.oauth2ResourceServer(server -> server
                    .bearerTokenResolver(request -> request.getCookies() == null
                            ? null
                            : Arrays.stream(request.getCookies())
                                    .filter(cookie -> cookie.getName().equals("token"))
                                    .map(Cookie::getValue)
                                    .findFirst()
                                    .orElse(null))
                    .jwt(Customizer.withDefaults()));
            return http.build(); // CSRF protection is on: nothing turns it off
        }
    }

    @Test
    void aTokenReadFromACookieIsExemptFromTheProtection() throws Exception {
        try (var bank = new Bank(TokenInACookie.class);
                var browser = new Browser()) {
            assertThat(browser.send(transfer(bank)).statusCode()).isEqualTo(403);

            var forged = transfer(bank).header("Origin", "http://evil.example");
            bank.tokenCookie(forged);

            assertThat(browser.send(forged).statusCode()).isEqualTo(200);
        }
    }

    private static HttpRequest.Builder transfer(Bank bank) {
        return HttpRequest.newBuilder(URI.create(bank.address + "/transfer"))
                .header("Content-Type", "application/x-www-form-urlencoded")
                .POST(HttpRequest.BodyPublishers.ofString("amount=1&to=ben"));
    }
}
