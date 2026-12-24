package springlab.signinwithsomebodyelse;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

/**
 * Proves that the "Now build it" solution does what "You are done when" says. Both runs the two
 * application.yaml files of the solution, with other ports. TheSecretTest proves what its
 * NeedsShopSecret class does.
 */
class BuildItTest {

    @Test
    void afterSigningOutAnaIsAskedForHerPasswordAgain() throws Exception {
        try (var both = new Both(SignOutEverywhere.class, NeedsShopSecret.class)) {
            assertThat(both.open(both.shopAddress + "/account")).isEqualTo("account of ana");
            both.signOut();
            both.taken();

            assertThat(both.open(both.shopAddress + "/account")).isEqualTo("account of ana");
            assertThat(both.taken()).anyMatch(got -> got.sent().contains("password"));
        }
    }
}
