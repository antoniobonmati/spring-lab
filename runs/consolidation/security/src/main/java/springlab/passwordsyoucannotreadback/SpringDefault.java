package springlab.passwordsyoucannotreadback;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;

@Configuration
public class SpringDefault {

    @Bean
    PasswordEncoder encoder() {
        return PasswordEncoderFactories
                .createDelegatingPasswordEncoder();
    }
}
