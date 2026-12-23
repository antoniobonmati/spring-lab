package springlab.whatatokenproves;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;
import org.springframework.boot.SpringBootVersion;
import org.springframework.boot.builder.SpringApplicationBuilder;
import springlab.Recording;
import springlab.securityindepth.Pom;

/** Seven tokens, sent to an API with two ways of checking them. */
class WhatATokenProvesTest {

    static final String ISSUER = "https://sign-in.example";

    /** The application.yaml of each run. Only the keys' address differs from what really ran. */
    private static final String KEYS_ONLY = """
            spring.security.oauth2.resourceserver.jwt:
              jwk-set-uri: https://sign-in.example/keys
            """;

    private static final String CHECKED = KEYS_ONLY + """
              issuer-uri: https://sign-in.example
              audiences: shop-api
            """;

    /** The status, and why the token was refused. */
    record Answer(int status, String reason) {}

    /** What the token says, and what each API answered. */
    record Run(Map<String, Object> claims, String expires, Answer keysOnly, Answer checked) {}

    private record Token(String sent, Map<String, Object> claims, String expires) {}

    private static final Pattern REASON = Pattern.compile("error_description=\"([^\"]*)\"");

    @Test
    void recordsSevenTokensWithEachConfiguration() throws Exception {
        try (var signIn = new SignIn()) {
            var tokens = tokens(signIn);
            var keysOnly = send(tokens, KEYS_ONLY.replace(ISSUER + "/keys", signIn.keysAddress()));
            var checked = send(tokens, CHECKED.replace(ISSUER + "/keys", signIn.keysAddress()));

            Map<String, Run> runs = new LinkedHashMap<>();
            tokens.forEach((name, token) -> runs.put(
                    name, new Run(token.claims(), token.expires(), keysOnly.get(name), checked.get(name))));

            var accepted = List.of("asIssued", "expiredJustNow", "noExpiry");
            for (var run : runs.entrySet()) {
                String name = run.getKey();
                boolean otherApi = name.equals("otherAudience");
                assertThat(run.getValue().keysOnly().status()).as(name)
                        .isEqualTo(accepted.contains(name) || otherApi ? 200 : 401);
                assertThat(run.getValue().checked().status()).as(name)
                        .isEqualTo(accepted.contains(name) ? 200 : 401);
            }
            assertThat(runs.get("changed").keysOnly().reason()).isEqualTo("Signed JWT rejected: Invalid signature");
            assertThat(runs.get("otherKey").keysOnly().reason()).isEqualTo("Signed JWT rejected: Invalid signature");
            assertThat(runs.get("expired").keysOnly().reason()).isEqualTo("Jwt expired at ‹time›");
            assertThat(runs.get("otherAudience").checked().reason()).isEqualTo("The aud claim is not valid");

            Map<String, Object> recording = new LinkedHashMap<>();
            recording.put("springBoot", SpringBootVersion.getVersion());
            recording.put("runs", runs);
            recording.put("keysOnly", KEYS_ONLY.strip());
            recording.put("checked", CHECKED.strip());
            recording.put("controller", Recording.source(OrdersController.class));
            recording.put("dependency", Pom.dependency("spring-boot-starter-security-oauth2-resource-server"));
            recording.put("tokens", Recording.source(springlab.whatatokenproves.buildit.Tokens.class));
            Recording.save("what-a-token-proves", recording);
        }
    }

    /** The claims are made up. The times are said from now, and the signature is never shown. */
    private static Map<String, Token> tokens(SignIn signIn) {
        Map<String, Object> ana = claims("ana", "shop-api");
        String good = SignIn.token(signIn.key, ana, 300);
        Map<String, Token> tokens = new LinkedHashMap<>();
        tokens.put("asIssued", new Token(good, ana, "in 5 minutes"));
        tokens.put("changed", new Token(
                SignIn.changed(good, "\"ana\"", "\"ben\""), claims("ben", "shop-api"), "in 5 minutes"));
        tokens.put("otherKey", new Token(SignIn.token(SignIn.newKey(), ana, 300), ana, "in 5 minutes"));
        tokens.put("expiredJustNow", new Token(SignIn.token(signIn.key, ana, -30), ana, "30 seconds ago"));
        tokens.put("expired", new Token(SignIn.token(signIn.key, ana, -300), ana, "5 minutes ago"));
        tokens.put("noExpiry", new Token(SignIn.token(signIn.key, ana, null), ana, "never: there is no exp claim"));
        Map<String, Object> payroll = claims("ana", "payroll-api");
        tokens.put("otherAudience", new Token(SignIn.token(signIn.key, payroll, 300), payroll, "in 5 minutes"));
        return tokens;
    }

    private static Map<String, Object> claims(String who, String audience) {
        Map<String, Object> claims = new LinkedHashMap<>();
        claims.put("sub", who);
        claims.put("iss", ISSUER);
        claims.put("aud", audience);
        claims.put("scope", "orders.read");
        return claims;
    }

    private static Map<String, Answer> send(Map<String, Token> tokens, String yaml) throws Exception {
        Map<String, Answer> answers = new LinkedHashMap<>();
        Path settings = Files.createTempFile("application", ".yaml"); // an address, never a key
        settings.toFile().deleteOnExit();
        Files.writeString(settings, yaml);
        try (var app = new SpringApplicationBuilder(App.class, OrdersController.class)
                        .run(with("--spring.config.additional-location=file:" + settings));
                var http = HttpClient.newHttpClient()) {
            var address = URI.create(
                    "http://127.0.0.1:" + app.getEnvironment().getProperty("local.server.port") + "/orders");
            for (var token : tokens.entrySet()) {
                var response = http.send(
                        HttpRequest.newBuilder(address)
                                .header("Authorization", "Bearer " + token.getValue().sent())
                                .build(),
                        HttpResponse.BodyHandlers.ofString());
                var reason = REASON.matcher(response.headers().firstValue("WWW-Authenticate").orElse(""));
                answers.put(token.getKey(), new Answer(
                        response.statusCode(),
                        reason.find()
                                ? reason.group(1)
                                        .replace("An error occurred while attempting to decode the Jwt: ", "")
                                        .replaceAll("\\d{4}-\\d\\d-\\d\\dT[\\d:.]+Z", "‹time›")
                                : ""));
                if (response.statusCode() == 200) {
                    assertThat(response.body()).isEqualTo("orders of " + token.getValue().claims().get("sub"));
                }
            }
        }
        return answers;
    }

    static String[] with(String... settings) {
        String[] all = java.util.Arrays.copyOf(settings, settings.length + 2);
        all[settings.length] = "--server.address=127.0.0.1";
        all[settings.length + 1] = "--server.port=0";
        return all;
    }
}
