package springlab.setalimitonwaiting;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import org.springframework.context.annotation.Bean;
import org.springframework.web.filter.OncePerRequestFilter;

/** Notes, on the server, the order in which the shop finishes its requests. */
class Answered {

    static final List<String> PATHS = new CopyOnWriteArrayList<>();

    @Bean
    OncePerRequestFilter answeredFilter() {
        return new OncePerRequestFilter() {
            @Override
            protected void doFilterInternal(HttpServletRequest request,
                    HttpServletResponse response, FilterChain chain)
                    throws ServletException, IOException {
                chain.doFilter(request, response);
                PATHS.add(request.getRequestURI());
            }
        };
    }
}
