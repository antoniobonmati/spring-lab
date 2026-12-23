package springlab.signinwithsomebodyelse;

import org.springframework.boot.SpringBootConfiguration;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;

/**
 * The sign-in server of this lesson: Spring's own authorization server, set up by properties,
 * started by the test on this machine. Never a real provider.
 */
@SpringBootConfiguration
@EnableAutoConfiguration
class SignInServer {}
