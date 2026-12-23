package springlab.passwordsyoucannotreadback;

import org.springframework.boot.SpringBootConfiguration;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.context.annotation.Import;

/** The application. Each run adds one PasswordEncoder. */
@SpringBootConfiguration
@EnableAutoConfiguration
@Import({Accounts.class, MeController.class})
public class ShopApp {}
