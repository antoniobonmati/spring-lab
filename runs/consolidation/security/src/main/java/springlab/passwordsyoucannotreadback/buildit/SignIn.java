package springlab.passwordsyoucannotreadback.buildit;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;

@Configuration
public class SignIn {

    @Bean
    PasswordEncoder encoder() {
        return PasswordEncoderFactories
                .createDelegatingPasswordEncoder();
    }

    // The password comes from outside the code: the variable APP_PASSWORD
    @Bean
    UserDetailsService users(
            PasswordEncoder encoder, @Value("${app.password}") String password) {
        return new InMemoryUserDetailsManager(User.withUsername("ana")
                .password(encoder.encode(password))
                .roles("USER")
                .build());
    }
}
