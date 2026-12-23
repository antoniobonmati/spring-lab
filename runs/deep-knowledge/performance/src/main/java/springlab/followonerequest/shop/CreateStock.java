package springlab.followonerequest.shop;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class CreateStock implements Stock {

    private final RestClient http;

    CreateStock(@Value("${stock.url}") String url) {
        this.http = RestClient.create(url); // a client Spring Boot never saw
    }

    @Override
    public int count() {
        return http.get().uri("/stock").retrieve().body(Integer.class);
    }
}
