package springlab.testaplainclass.exclusive.three;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import springlab.testaplainclass.exclusive.Loan;

class LoanTest {

    private final Loan loan = new Loan();

    @Test
    void aFewDaysIsNotLate() {
        assertThat(loan.isLate(3)).isFalse();
    }

    @Test
    void theFourteenthDayIsNotLate() {
        assertThat(loan.isLate(14)).isFalse();
    }

    @Test
    void manyDaysIsLate() {
        assertThat(loan.isLate(20)).isTrue();
    }
}
