package springlab.passwordsyoucannotreadback;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;

/** The accounts, kept in memory. Spring Security asks it who is signing in. */
public class Accounts implements UserDetailsService {

    private final Map<String, String> stored = new ConcurrentHashMap<>();
    private final PasswordEncoder encoder;

    Accounts(PasswordEncoder encoder) {
        this.encoder = encoder;
    }

    public void register(String name, String password) {
        stored.put(name, encoder.encode(password));
    }

    /** What is kept for one account: what somebody who steals the data would read. */
    public String stored(String name) {
        return stored.get(name);
    }

    @Override
    public UserDetails loadUserByUsername(String name) {
        String password = stored.get(name);
        if (password == null) {
            throw new UsernameNotFoundException(name);
        }
        return User.withUsername(name).password(password).roles("USER").build();
    }
}
