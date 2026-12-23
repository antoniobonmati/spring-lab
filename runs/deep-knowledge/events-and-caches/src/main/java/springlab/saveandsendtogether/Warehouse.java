package springlab.saveandsendtogether;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/** The warehouse's queue, another system: it takes no part in the shop's transactions. */
@Component
public class Warehouse {

    private final RestClient http;

    Warehouse(RestClient.Builder builder, @Value("${warehouse.url}") String url) {
        this.http = builder.baseUrl(url).build();
    }

    public void send(String item) {
        http.post().uri("/messages").body(item).retrieve().toBodilessEntity();
    }
}
