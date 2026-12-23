package springlab.whycsrfexists;

import jakarta.servlet.DispatcherType;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
public class TokenBank {

    @Bean
    SecurityFilterChain bank(HttpSecurity http, @Value("${bank.csrf:true}") boolean csrf) {
        http.authorizeHttpRequests(requests -> requests
                .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
                .anyRequest().authenticated());
        http.oauth2ResourceServer(server -> server.jwt(Customizer.withDefaults())); // a token
        if (!csrf) {
            http.csrf(AbstractHttpConfigurer::disable); // only for this lesson
        }
        return http.build();
    }
}
