package springlab.letthebrowserin.buildit;

import java.util.List;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

@Configuration
public class BookRules {

    @Bean
    SecurityFilterChain rules(HttpSecurity http) {
        http.authorizeHttpRequests(urls -> urls
            .anyRequest().authenticated());
        // Answers the preflight, before the sign-in.
        http.cors(Customizer.withDefaults());
        http.httpBasic(Customizer.withDefaults());
        return http.build();
    }

    // Spring Security looks for this name.
    @Bean
    CorsConfigurationSource corsConfigurationSource() {
        var allowed = new CorsConfiguration();
        allowed.setAllowedOrigins(
            List.of("http://localhost:4200"));
        allowed.setAllowedMethods(List.of("GET"));
        allowed.setAllowedHeaders(
            List.of("Authorization"));
        var source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/books", allowed);
        return source;
    }
}
