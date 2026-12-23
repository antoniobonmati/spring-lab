package springlab.afreshobjecteverytime;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Scope;

@Configuration
public class PrototypeDraft {

    @Bean
    @Scope("prototype")
    Draft draft(Journal journal) {
        return new Draft(journal);
    }
}
