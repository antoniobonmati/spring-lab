package springlab.everyrequestpassesafilter.buildit;

import jakarta.servlet.DispatcherType;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
public class BookRules {

    @Bean
    SecurityFilterChain rules(HttpSecurity http) {
        http.authorizeHttpRequests(urls -> urls
            // The second pass, to write an error.
            .dispatcherTypeMatchers(
                DispatcherType.ERROR)
            .permitAll()
            .requestMatchers(HttpMethod.GET,
                "/books", "/books/*")
            .permitAll()
            .anyRequest().authenticated());
        http.httpBasic(Customizer.withDefaults());
        return http.build();
    }
}
