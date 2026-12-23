package springlab.howmanyconnections;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/** Another company's service, and today a slow one. */
@Component
public class Courier {

    private final RestClient http;

    Courier(RestClient.Builder builder, @Value("${courier.url}") String url) {
        this.http = builder.baseUrl(url).build();
    }

    public int days(String item) {
        return http.get().uri("/delivery/{item}", item).retrieve().body(Integer.class);
    }
}
