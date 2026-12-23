package springlab.everyrequestpassesafilter;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
public class OpenProducts {

    @Bean
    SecurityFilterChain rules(HttpSecurity http) {
        http.authorizeHttpRequests(urls -> urls
            .requestMatchers(HttpMethod.GET,
                "/products", "/products/*")
            .permitAll()
            .anyRequest().authenticated());
        http.httpBasic(Customizer.withDefaults());
        return http.build();
    }
}
