package springlab.whycsrfexists;

import jakarta.servlet.DispatcherType;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@Import(Users.class)
public class CookieBank {

    @Bean
    SecurityFilterChain bank(HttpSecurity http, @Value("${bank.csrf:true}") boolean csrf) {
        http.authorizeHttpRequests(requests -> requests
                .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
                .anyRequest().authenticated());
        http.formLogin(Customizer.withDefaults()); // signed in, then a session cookie
        if (!csrf) {
            http.csrf(AbstractHttpConfigurer::disable); // only for this lesson
        }
        return http.build();
    }
}
