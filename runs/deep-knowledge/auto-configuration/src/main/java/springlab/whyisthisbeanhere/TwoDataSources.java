package springlab.whyisthisbeanhere;

import javax.sql.DataSource;
import org.springframework.boot.jdbc.DataSourceBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class TwoDataSources {

    @Bean
    DataSource orders() {
        return DataSourceBuilder.create().url("jdbc:h2:mem:orders").build();
    }

    @Bean
    DataSource reports() {
        return DataSourceBuilder.create().url("jdbc:h2:mem:reports").build();
    }
}
