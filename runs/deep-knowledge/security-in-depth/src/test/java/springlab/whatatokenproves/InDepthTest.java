package springlab.whatatokenproves;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.nimbusds.jose.jwk.gen.RSAKeyGenerator;
import com.nimbusds.jose.jwk.source.CachingJWKSetSource;
import com.nimbusds.jose.jwk.source.JWKSetBasedJWKSource;
import com.nimbusds.jose.proc.JWSVerificationKeySelector;
import com.nimbusds.jose.proc.SecurityContext;
import com.nimbusds.jwt.proc.ConfigurableJWTProcessor;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.security.oauth2.server.resource.autoconfigure.JwkSetUriJwtDecoderBuilderCustomizer;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.jwt.JwtTimestampValidator;
import org.springframework.security.oauth2.jwt.JwtValidationException;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** Proves what the lesson's "In depth" says. */
class InDepthTest {

    private static final String JWKS = "--spring.security.oauth2.resourceserver.jwt.jwk-set-uri=";

    @RestController
    static class Authorities {

        @GetMapping("/authorities")
        String authorities(Authentication who) {
            return String.join(" ", who.getAuthorities().stream()
                    .map(GrantedAuthority::getAuthority)
                    .toList());
        }
    }

    @Test
    void theKeysAreKeptAndNobodyIsAskedAboutATokenAgain() throws Exception {
        try (var signIn = new SignIn();
                var app = start(JWKS + signIn.keysAddress())) {
            String token = SignIn.token(signIn.key, Map.of("sub", "ana"), 300);
            for (int i = 0; i < 3; i++) {
                assertThat(get(app, "/authorities", token).statusCode()).isEqualTo(200);
            }
            assertThat(signIn.keysAsked).hasValue(1);

            var next = new RSAKeyGenerator(2048).keyID("next").generate();
            String unknown = SignIn.token(next, Map.of("sub", "ana"), 300);
            assertThat(get(app, "/authorities", unknown).statusCode()).isEqualTo(401);
            assertThat(signIn.keysAsked).hasValue(2);
        }
    }

    @Test
    void theDecoderKeepsTheKeysForFiveMinutesByDefault() throws Exception {
        var processor = new AtomicReference<ConfigurableJWTProcessor<SecurityContext>>();
        JwkSetUriJwtDecoderBuilderCustomizer watch =
                builder -> builder.jwtProcessorCustomizer(processor::set);
        try (var signIn = new SignIn()) {
            new SpringApplicationBuilder(App.class)
                    .initializers(context -> context.getBeanFactory().registerSingleton("watch", watch))
                    .run(WhatATokenProvesTest.with(JWKS + signIn.keysAddress()))
                    .close();
        }
        var keys = ((JWSVerificationKeySelector<?>) processor.get().getJWSKeySelector()).getJWKSource();
        var kept = (CachingJWKSetSource<?>) ((JWKSetBasedJWKSource<?>) keys).getJWKSetSource();
        assertThat(kept.getTimeToLive()).isEqualTo(Duration.ofMinutes(5).toMillis());
    }

    @Test
    void scopesBecomeAuthoritiesAndRolesDoNotUnlessAskedFor() throws Exception {
        try (var signIn = new SignIn()) {
            String token = SignIn.token(
                    signIn.key, Map.of("sub", "ana", "scope", "orders.read", "roles", List.of("admin")), 300);
            try (var app = start(JWKS + signIn.keysAddress())) {
                assertThat(get(app, "/authorities", token).body().split(" "))
                        .contains("SCOPE_orders.read")
                        .noneMatch(authority -> authority.contains("admin"));
            }
            try (var app = start(
                    JWKS + signIn.keysAddress(),
                    "--spring.security.oauth2.resourceserver.jwt.authorities-claim-name=roles")) {
                // The claim is read now, still with the prefix for scopes.
                assertThat(get(app, "/authorities", token).body().split(" "))
                        .contains("SCOPE_admin")
                        .doesNotContain("SCOPE_orders.read", "ROLE_admin");
            }
            try (var app = start(
                    JWKS + signIn.keysAddress(),
                    "--spring.security.oauth2.resourceserver.jwt.authorities-claim-name=roles",
                    "--spring.security.oauth2.resourceserver.jwt.authority-prefix=ROLE_")) {
                assertThat(get(app, "/authorities", token).body().split(" "))
                        .contains("ROLE_admin")
                        .doesNotContain("SCOPE_orders.read");
            }
        }
    }

    @Test
    void anIssuerThatIsNotTheExpectedOneIsRefusedOnlyWhenOneIsExpected() throws Exception {
        try (var signIn = new SignIn()) {
            String token = SignIn.token(signIn.key, Map.of("sub", "ana", "iss", "https://elsewhere.example"), 300);
            try (var app = start(JWKS + signIn.keysAddress())) {
                assertThat(get(app, "/authorities", token).statusCode()).isEqualTo(200);
            }
            try (var app = start(
                    JWKS + signIn.keysAddress(),
                    "--spring.security.oauth2.resourceserver.jwt.issuer-uri=https://sign-in.example")) {
                assertThat(get(app, "/authorities", token).statusCode()).isEqualTo(401);
            }
        }
    }

    @Test
    void theSixtySecondsOfGraceCanBeTakenAway() throws Exception {
        try (var signIn = new SignIn()) {
            var decoder = NimbusJwtDecoder.withPublicKey(signIn.key.toRSAPublicKey()).build();
            String token = SignIn.token(signIn.key, Map.of("sub", "ana"), -30);
            assertThat(decoder.decode(token).getSubject()).isEqualTo("ana");

            decoder.setJwtValidator(
                    JwtValidators.createDefaultWithValidators(new JwtTimestampValidator(Duration.ZERO)));
            assertThatThrownBy(() -> decoder.decode(token)).isInstanceOf(JwtValidationException.class);
        }
    }

    @Test
    void whoeverHoldsATokenCanReadIt() throws Exception {
        String token = SignIn.token(SignIn.newKey(), Map.of("sub", "ana"), 300);
        var payload = new String(Base64.getUrlDecoder().decode(token.split("\\.")[1]), StandardCharsets.UTF_8);
        assertThat(payload).contains("\"sub\":\"ana\""); // no key was needed
    }

    private static ConfigurableApplicationContext start(String... settings) {
        return new SpringApplicationBuilder(App.class, Authorities.class)
                .run(WhatATokenProvesTest.with(settings));
    }

    private static HttpResponse<String> get(ConfigurableApplicationContext app, String path, String token)
            throws Exception {
        try (var http = HttpClient.newHttpClient()) {
            var address = URI.create("http://127.0.0.1:" + app.getEnvironment().getProperty("local.server.port") + path);
            return http.send(
                    HttpRequest.newBuilder(address).header("Authorization", "Bearer " + token).build(),
                    HttpResponse.BodyHandlers.ofString());
        }
    }
}
