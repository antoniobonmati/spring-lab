package springlab.signinwithsomebodyelse;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.oauth2.client.oidc.web.logout.OidcClientInitiatedLogoutSuccessHandler;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
public class SignOutEverywhere {

    @Bean
    SecurityFilterChain shop(HttpSecurity http, ClientRegistrationRepository signInServers) {
        // After the shop has signed Ana out, send her browser to the sign-in server to do the same.
        var there = new OidcClientInitiatedLogoutSuccessHandler(signInServers);
        there.setPostLogoutRedirectUri("{baseUrl}/"); // and then back here
        http.authorizeHttpRequests(requests -> requests.anyRequest().authenticated());
        http.oauth2Login(Customizer.withDefaults());
        http.logout(logout -> logout.logoutSuccessHandler(there));
        return http.build();
    }
}
