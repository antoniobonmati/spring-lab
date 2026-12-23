package springlab.whycsrfexists;

import static org.assertj.core.api.Assertions.assertThat;

import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.gen.RSAKeyGenerator;
import com.nimbusds.jose.jwk.source.ImmutableJWKSet;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpRequest;
import java.nio.charset.StandardCharsets;
import java.security.interfaces.RSAPublicKey;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.UUID;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.context.support.GenericApplicationContext;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import springlab.securityindepth.Browser;

/** One of the banks, running, and how Ana's own browser and page talk to it. */
final class Bank implements AutoCloseable {

    final String address;
    /** Made for this run and written nowhere. */
    private final String password = UUID.randomUUID().toString();
    private final String token;
    private final Class<?> rules;
    private final ConfigurableApplicationContext app;

    Bank(Class<?> rules, String... settings) throws JOSEException {
        this(rules, List.of(Account.class), settings);
    }

    Bank(Class<?> rules, List<Class<?>> controllers, String... settings) throws JOSEException {
        this.rules = rules;
        RSAKey key = new RSAKeyGenerator(2048).generate();
        var claims = JwtClaimsSet.builder().subject("ana").expiresAt(Instant.now().plusSeconds(300)).build();
        token = new NimbusJwtEncoder(new ImmutableJWKSet<>(new JWKSet(key)))
                .encode(JwtEncoderParameters.from(JwsHeader.with(SignatureAlgorithm.RS256).build(), claims))
                .getTokenValue();
        RSAPublicKey publicKey = key.toRSAPublicKey();

        var sources = new ArrayList<Class<?>>(List.of(App.class, rules));
        sources.addAll(controllers);
        var args = new ArrayList<>(List.of(
                "--server.address=127.0.0.1", "--server.port=0", "--bank.password=" + password));
        args.addAll(List.of(settings));
        app = new SpringApplicationBuilder(sources.toArray(Class<?>[]::new))
                // Only a bank that asks for a token ever uses this.
                .initializers(context -> ((GenericApplicationContext) context).registerBean(
                        JwtDecoder.class, () -> NimbusJwtDecoder.withPublicKey(publicKey).build()))
                .run(args.toArray(String[]::new));
        address = "http://127.0.0.1:" + app.getEnvironment().getProperty("local.server.port");
    }

    /** Ana signs in, the way this bank does it. */
    void signIn(Browser browser) throws IOException, InterruptedException {
        if (rules == CookieBank.class) {
            var signedIn = browser.submit(
                    browser.get(address + "/login"), "&username=ana&password=" + Browser.encode(password));
            assertThat(signedIn.statusCode()).isEqualTo(302);
        }
        assertThat(balance(browser)).isEqualTo(100);
    }

    /**
     * What her browser puts on any request to this bank, whoever's page made it, beside the cookies
     * the test's browser adds anyway: a name and password typed once at its own prompt.
     */
    void addByTheBrowser(HttpRequest.Builder request) {
        if (rules == BasicBank.class) basic(request);
    }

    /** Her balance, as the bank's own page asks for it: with the token where there is one. */
    int balance(Browser browser) throws IOException, InterruptedException {
        var request = HttpRequest.newBuilder(URI.create(address + "/balance"));
        sign(request);
        var response = browser.send(request);
        assertThat(response.statusCode()).isEqualTo(200);
        return Integer.parseInt(response.body());
    }

    /** What the bank's own page adds, beside what the browser does by itself. */
    void sign(HttpRequest.Builder request) {
        if (rules == BasicBank.class) basic(request);
        if (rules == TokenBank.class) request.header("Authorization", "Bearer " + token);
    }

    /** Her token as a cookie, which a browser would then add to every request. */
    void tokenCookie(HttpRequest.Builder request) {
        request.header("Cookie", "token=" + token);
    }

    /** Ana's name and password, as HTTP Basic sends them. */
    void basic(HttpRequest.Builder request) {
        request.header("Authorization", "Basic " + Base64.getEncoder()
                .encodeToString(("ana:" + password).getBytes(StandardCharsets.UTF_8)));
    }

    @Override
    public void close() {
        app.close();
    }
}
