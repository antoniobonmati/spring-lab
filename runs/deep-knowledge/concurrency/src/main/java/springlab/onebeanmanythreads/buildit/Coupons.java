package springlab.onebeanmanythreads.buildit;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class Coupons {

    private final JdbcClient jdbc;

    Coupons(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Transactional
    public boolean redeem(String code, String who) {
        // No lock in Java: only the thread whose update finds the coupon unused gets it.
        return jdbc.sql("update coupon set redeemed_by = ? "
                                + "where code = ? and redeemed_by is null")
                        .params(who, code)
                        .update()
                == 1;
    }
}
