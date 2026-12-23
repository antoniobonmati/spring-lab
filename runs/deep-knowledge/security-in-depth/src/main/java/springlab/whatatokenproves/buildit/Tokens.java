package springlab.whatatokenproves.buildit;

import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.gen.RSAKeyGenerator;
import com.nimbusds.jose.jwk.source.ImmutableJWKSet;
import java.time.Instant;
import java.util.List;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtAudienceValidator;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.security.oauth2.jwt.JwtTimestampValidator;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;

@Configuration
public class Tokens {

    /** A key pair made at startup and kept in memory, to try things out. */
    private final RSAKey key;

    Tokens() throws JOSEException {
        key = new RSAKeyGenerator(2048).keyID("try-out").generate();
    }

    @Bean
    JwtDecoder decoder() throws JOSEException {
        var decoder = NimbusJwtDecoder.withPublicKey(key.toRSAPublicKey()).build();
        var expires = new JwtTimestampValidator();
        expires.setAllowEmptyExpiryClaim(false); // a token must say when it ends
        decoder.setJwtValidator(JwtValidators.createDefaultWithValidators(
                expires, new JwtAudienceValidator("books-api"))); // and that it is for us
        return decoder;
    }

    @Bean
    CommandLineRunner tryThreeTokens(JwtDecoder decoder) {
        var encoder = new NimbusJwtEncoder(new ImmutableJWKSet<>(new JWKSet(key)));
        return args -> {
            for (String kind : List.of("books-api", "payroll-api", "no expiry")) {
                var claims = JwtClaimsSet.builder()
                        .subject("ana")
                        .audience(List.of(kind.equals("payroll-api") ? kind : "books-api"));
                if (!kind.equals("no expiry")) {
                    claims.expiresAt(Instant.now().plusSeconds(60));
                }
                var header = JwsHeader.with(SignatureAlgorithm.RS256).build();
                String token = encoder.encode(JwtEncoderParameters.from(header, claims.build()))
                        .getTokenValue();
                String outcome;
                try {
                    decoder.decode(token);
                    outcome = "accepted";
                } catch (JwtException refused) {
                    outcome = "refused";
                }
                LoggerFactory.getLogger(Tokens.class).info("{}: {}", kind, outcome);
            }
        };
    }
}
