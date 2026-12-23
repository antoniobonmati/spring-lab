package springlab.itrantwice;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class ClaimsTheRun {

    private final JdbcClient jdbc;
    private final ReportMail mail;

    ClaimsTheRun(JdbcClient jdbc, ReportMail mail) {
        this.jdbc = jdbc;
        this.mail = mail;
    }

    @Scheduled(cron = "${report.cron:0 0 3 * * *}")
    void sendReport() {
        // One row for each day: only the copy that writes it goes on. The row stays.
        int claimed = jdbc.sql("insert into job_run (job, day) "
                        + "values ('report', current_date) on conflict do nothing")
                .update();
        if (claimed == 1) {
            mail.send();
        }
    }
}
