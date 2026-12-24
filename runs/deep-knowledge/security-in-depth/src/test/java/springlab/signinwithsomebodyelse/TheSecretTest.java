package springlab.signinwithsomebodyelse;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;

/** What becomes of the client secret: missing from the environment, or kept as a hash. */
class TheSecretTest {

    @Test
    void theYamlAloneStartsWithoutTheSecretAndItsTextIsTheSecret() throws Exception {
        try (var both = new Both((String) null)) {
            assertThat(both.open(both.shopAddress + "/account")).isEqualTo("account of ana");
            assertThat(both.shop.getBean(ClientRegistrationRepository.class)
                            .findByRegistrationId("sign-in")
                            .getClientSecret())
                    .isEqualTo("${SHOP_SECRET}");
        }
    }

    @Test
    void withTheSolutionsClassTheShopDoesNotStartWithoutTheSecret() {
        assertThatThrownBy(() -> new Both((String) null, NeedsShopSecret.class).close())
                .hasStackTraceContaining("Could not resolve placeholder 'SHOP_SECRET'");
    }

    @Test
    void withTheSolutionsClassTheServerDoesNotStartWithoutTheSecret() throws Exception {
        Path settings = Files.createTempFile("application", ".yaml");
        settings.toFile().deleteOnExit();
        Files.writeString(settings, Both.SERVER_YAML);
        assertThatThrownBy(() -> new SpringApplicationBuilder(SignInServer.class, NeedsShopSecret.class)
                        .run(
                                "--spring.config.additional-location=file:" + settings,
                                "--ANA_PASSWORD=" + UUID.randomUUID(),
                                "--server.address=127.0.0.1",
                                "--server.port=0")
                        .close())
                .hasStackTraceContaining("Could not resolve placeholder 'SHOP_SECRET'");
    }

    @Test
    void theServerCanKeepOnlyABcryptHashOfTheSecret() throws Exception {
        String secret = UUID.randomUUID().toString();
        String hash = "{bcrypt}" + new BCryptPasswordEncoder().encode(secret);
        try (var both = new Both(
                secret,
                List.of("--spring.security.oauth2.authorizationserver.client.shop.registration.client-secret=" + hash))) {
            assertThat(both.open(both.shopAddress + "/account")).isEqualTo("account of ana");
        }
    }
}
