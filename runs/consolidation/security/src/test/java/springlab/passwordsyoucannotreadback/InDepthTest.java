package springlab.passwordsyoucannotreadback;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import springlab.security.Client;

/** Proves what the lesson's "In depth" says. */
class InDepthTest {

    private final String password = UUID.randomUUID().toString();

    @Test
    void encodingAgainGivesAnotherValueSoOnlyMatchesCanCompare() {
        try (var app = Client.start(ShopApp.class, SpringDefault.class)) {
            var encoder = app.getBean(PasswordEncoder.class);
            String stored = encoder.encode(password);

            assertThat(encoder.encode(password)).isNotEqualTo(stored);
            assertThat(encoder.matches(password, stored)).isTrue();
        }
    }

    @Test
    void aValueFromAnOlderWayStillMatchesAndAsksToBeEncodedAgain() {
        try (var app = Client.start(ShopApp.class, SpringDefault.class)) {
            var encoder = app.getBean(PasswordEncoder.class);
            String old = "{noop}" + password;

            assertThat(encoder.matches(password, old)).isTrue();
            assertThat(encoder.upgradeEncoding(old)).isTrue();
            assertThat(encoder.upgradeEncoding(encoder.encode(password))).isFalse();
        }
    }

    @Test
    void theNumberInTheValueSetsHowSlowTheWorkIs() {
        assertThat(new BCryptPasswordEncoder(12).encode(password)).startsWith("$2a$12$");
    }

    @Test
    void aPasswordOverSeventyTwoBytesIsRefused() {
        try (var app = Client.start(ShopApp.class, SpringDefault.class)) {
            var encoder = app.getBean(PasswordEncoder.class);

            assertThatThrownBy(() -> encoder.encode("x".repeat(73)))
                    .isInstanceOf(IllegalArgumentException.class);
        }
    }
}
