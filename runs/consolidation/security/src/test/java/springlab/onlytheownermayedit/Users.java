package springlab.onlytheownermayedit;

import java.util.UUID;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;

/** The accounts of these tests, with a password made up for this run of them. */
@Configuration
class Users {

    static final String PASSWORD = UUID.randomUUID().toString();

    @Bean
    UserDetailsService accounts() {
        return new InMemoryUserDetailsManager(
                user("ana", "USER"), user("ben", "USER"), user("root", "ADMIN"));
    }

    private static UserDetails user(String name, String role) {
        var encoder = PasswordEncoderFactories.createDelegatingPasswordEncoder();
        return User.withUsername(name).password(encoder.encode(PASSWORD)).roles(role).build();
    }
}
