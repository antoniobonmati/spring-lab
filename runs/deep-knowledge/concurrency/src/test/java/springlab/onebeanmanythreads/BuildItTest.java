package springlab.onebeanmanythreads;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import springlab.onebeanmanythreads.buildit.CouponRunner;
import springlab.onebeanmanythreads.buildit.Coupons;
import springlab.testing.Database;

/** Proves that the "Now build it" solution does what "You are done when" says. */
@ExtendWith(OutputCaptureExtension.class)
class BuildItTest {

    @Test
    void oneOfTwoThreadsRedeemsTheCouponEveryTimeItStarts(CapturedOutput output) {
        Database database = Database.empty(); // kept from one start to the next, as yours would be
        for (int start = 0; start < 3; start++) {
            TwoThreads.start(database, "coupon-schema.sql", Coupons.class, CouponRunner.class)
                    .close();
        }
        assertThat(output.getOut().split("redeemed by 1 of 2 threads", -1)).hasSize(4);
    }
}
