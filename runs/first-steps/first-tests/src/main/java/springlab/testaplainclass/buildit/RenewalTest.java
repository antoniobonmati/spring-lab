package springlab.testaplainclass.buildit;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class RenewalTest {

    private final Renewal renewal = new Renewal();

    @Test
    void aNewLoanCanBeRenewed() {
        assertThat(renewal.allowed(0)).isTrue();
    }

    @Test
    void theSecondRenewalIsAllowed() {
        assertThat(renewal.allowed(1)).isTrue();
    }

    @Test
    void aThirdIsNot() {
        assertThat(renewal.allowed(2)).isFalse();
    }
}
