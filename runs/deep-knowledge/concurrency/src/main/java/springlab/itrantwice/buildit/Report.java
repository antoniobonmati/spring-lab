package springlab.itrantwice.buildit;

import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class Report {

    private final JdbcClient jdbc;

    Report(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Scheduled(cron = "${report.cron:*/10 * * * * *}") // every ten seconds, so you can watch it
    void send() {
        int claimed = jdbc.sql("insert into job_run (job, day) "
                        + "values ('report', current_date) on conflict do nothing")
                .update();
        if (claimed == 1) {
            LoggerFactory.getLogger(Report.class).info("report sent");
        }
    }
}
