package springlab.whatcananothertransactionsee.buildit;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

@Component
public class ReportRunner implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(ReportRunner.class);

    private final SalesReport report;

    ReportRunner(SalesReport report) {
        this.report = report;
    }

    @Override
    public void run(String... args) {
        log.info(report.totalTwice());
        log.info("after the report: {}", report.total());
    }
}
