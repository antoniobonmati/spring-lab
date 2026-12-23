package springlab.thefilterchainstepbystep.buildit;

import jakarta.servlet.DispatcherType;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
public class TwoChains {

    @Bean
    @Order(1) // asked first
    SecurityFilterChain api(HttpSecurity http) {
        http.securityMatcher("/api/**"); // its requests only
        http.authorizeHttpRequests(requests -> requests
                .anyRequest().authenticated());
        http.httpBasic(Customizer.withDefaults());
        return http.build();
    }

    @Bean
    @Order(2) // no securityMatcher: all the rest
    SecurityFilterChain pages(HttpSecurity http) {
        http.authorizeHttpRequests(requests -> requests
                // the second pass, to write an error
                .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
                .anyRequest().authenticated());
        http.formLogin(Customizer.withDefaults());
        return http.build();
    }
}
