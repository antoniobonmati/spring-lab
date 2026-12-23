package springlab.whatatokenproves;

import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.gen.RSAKeyGenerator;
import com.nimbusds.jose.util.Base64URL;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Stands for whoever signs tokens: a key made when the test runs, kept in memory only, and an
 * address where its public half is published.
 */
final class SignIn implements AutoCloseable {

    final RSAKey key = newKey();
    final AtomicInteger keysAsked = new AtomicInteger();
    private final HttpServer server;

    SignIn() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/keys", exchange -> {
            keysAsked.incrementAndGet();
            byte[] keys = new JWKSet(key.toPublicJWK()).toString().getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, keys.length);
            exchange.getResponseBody().write(keys);
            exchange.close();
        });
        server.start();
    }

    String keysAddress() {
        return "http://127.0.0.1:" + server.getAddress().getPort() + "/keys";
    }

    /** A key with the same name as ours: what somebody else would make to pass for us. */
    static RSAKey newKey() {
        try {
            return new RSAKeyGenerator(2048).keyID("shop").generate();
        } catch (JOSEException failure) {
            throw new IllegalStateException(failure);
        }
    }

    /** A signed token with these claims, expiring that many seconds from now, or never if null. */
    static String token(RSAKey key, Map<String, Object> claims, Integer expiresIn) {
        var set = new JWTClaimsSet.Builder();
        claims.forEach(set::claim);
        if (expiresIn != null) set.expirationTime(Date.from(Instant.now().plusSeconds(expiresIn)));
        var token = new SignedJWT(
                new JWSHeader.Builder(JWSAlgorithm.RS256).keyID(key.getKeyID()).build(), set.build());
        try {
            token.sign(new RSASSASigner(key));
        } catch (JOSEException failure) {
            throw new IllegalStateException(failure);
        }
        return token.serialize();
    }

    /** The same signature under another payload: the token, changed by whoever holds it. */
    static String changed(String token, String from, String to) {
        String[] parts = token.split("\\.");
        String payload = new Base64URL(parts[1]).decodeToString().replace(from, to);
        return parts[0] + "." + Base64URL.encode(payload) + "." + parts[2];
    }

    @Override
    public void close() {
        server.stop(0);
    }
}
