package springlab.onlytheownermayedit.buildit;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;

@Configuration
@EnableMethodSecurity
public class DraftSecurity {

    @Bean
    UserDetailsService users(
            @Value("${ana.password}") String ana, @Value("${ben.password}") String ben) {
        PasswordEncoder encoder = PasswordEncoderFactories
                .createDelegatingPasswordEncoder();
        return new InMemoryUserDetailsManager(
                user("ana", encoder.encode(ana)), user("ben", encoder.encode(ben)));
    }

    private static UserDetails user(String name, String password) {
        return User.withUsername(name).password(password).roles("USER").build();
    }
}
