package springlab.followonerequest.shop;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class BuilderStock implements Stock {

    private final RestClient http;

    BuilderStock(RestClient.Builder builder, @Value("${stock.url}") String url) {
        this.http = builder.baseUrl(url).build();
    }

    @Override
    public int count() {
        return http.get().uri("/stock").retrieve().body(Integer.class);
    }
}
