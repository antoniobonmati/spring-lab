package springlab.bornuseddestroyed;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ReportConfig {

    @Bean(destroyMethod = "")
    ReportFile reportFile() {
        return new ReportFile();
    }
}
