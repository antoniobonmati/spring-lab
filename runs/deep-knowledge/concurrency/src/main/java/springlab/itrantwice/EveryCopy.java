package springlab.itrantwice;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class EveryCopy {

    private final ReportMail mail;

    EveryCopy(ReportMail mail) {
        this.mail = mail;
    }

    @Scheduled(cron = "${report.cron:0 0 3 * * *}") // every night at three
    void sendReport() {
        mail.send();
    }
}
