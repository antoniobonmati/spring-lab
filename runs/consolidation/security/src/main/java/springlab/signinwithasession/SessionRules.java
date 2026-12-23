package springlab.signinwithasession;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
public class SessionRules {

    @Bean
    SecurityFilterChain rules(HttpSecurity http) {
        http.authorizeHttpRequests(urls -> urls
            .anyRequest().authenticated());
        // A sign-in page at /login. A session remembers who signed in.
        http.formLogin(Customizer.withDefaults());
        return http.build();
    }
}
