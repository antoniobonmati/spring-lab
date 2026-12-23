package springlab.letthebrowserin;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
public class SignInOnly {

    @Bean
    SecurityFilterChain rules(HttpSecurity http) {
        http.authorizeHttpRequests(urls -> urls
            .anyRequest().authenticated());
        http.httpBasic(Customizer.withDefaults());
        return http.build();
    }
}
