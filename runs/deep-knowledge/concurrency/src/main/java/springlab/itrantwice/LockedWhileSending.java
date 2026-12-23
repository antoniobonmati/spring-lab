package springlab.itrantwice;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class LockedWhileSending {

    private final JdbcClient jdbc;
    private final ReportMail mail;

    LockedWhileSending(JdbcClient jdbc, ReportMail mail) {
        this.jdbc = jdbc;
        this.mail = mail;
    }

    @Scheduled(cron = "${report.cron:0 0 3 * * *}")
    @Transactional // the lock is held until this transaction ends
    void sendReport() {
        boolean mine = jdbc.sql("select pg_try_advisory_xact_lock(42)")
                .query(Boolean.class)
                .single();
        if (mine) {
            mail.send();
        }
    }
}
