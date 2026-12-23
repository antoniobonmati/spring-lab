package springlab.yourbeanwins;

import com.fasterxml.jackson.annotation.JsonInclude.Include;
import org.springframework.boot.jackson.autoconfigure.JsonMapperBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OwnCustomizer {

    @Bean
    JsonMapperBuilderCustomizer skipNulls() {
        return builder -> builder.changeDefaultPropertyInclusion(
                value -> value.withValueInclusion(Include.NON_NULL));
    }
}
