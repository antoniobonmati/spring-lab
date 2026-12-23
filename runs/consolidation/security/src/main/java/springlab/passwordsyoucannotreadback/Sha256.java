package springlab.passwordsyoucannotreadback;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

@Configuration
public class Sha256 {

    @Bean
    PasswordEncoder encoder() {
        return new PasswordEncoder() {
            @Override
            public String encode(CharSequence password) {
                try {
                    byte[] hash = MessageDigest.getInstance("SHA-256")
                            .digest(password.toString().getBytes(StandardCharsets.UTF_8));
                    return HexFormat.of().formatHex(hash);
                } catch (NoSuchAlgorithmException e) {
                    throw new IllegalStateException(e);
                }
            }

            @Override
            public boolean matches(CharSequence password, String stored) {
                return encode(password).equals(stored);
            }
        };
    }
}
