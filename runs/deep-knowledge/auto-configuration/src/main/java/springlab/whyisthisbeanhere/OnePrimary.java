package springlab.whyisthisbeanhere;

import javax.sql.DataSource;
import org.springframework.boot.jdbc.DataSourceBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;

@Configuration
public class OnePrimary {

    @Bean
    @Primary
    DataSource orders() {
        return DataSourceBuilder.create().url("jdbc:h2:mem:orders").build();
    }

    @Bean
    DataSource reports() {
        return DataSourceBuilder.create().url("jdbc:h2:mem:reports").build();
    }
}
