package springlab.tryagaincarefully;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.resilience.annotation.Retryable;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.RestClient;

@Service
public class OrderKey implements Payments {

    private final RestClient bank;

    public OrderKey(RestClient.Builder builder, @Value("${bank.url}") String url) {
        this.bank = builder.baseUrl(url).build();
    }

    @Override
    @Retryable(includes = HttpServerErrorException.class, delay = 100)
    public void pay(long order) {
        bank.post().uri("/payments")
                .header("Idempotency-Key", "order-" + order)
                .body("{\"euros\": 25}")
                .retrieve()
                .toBodilessEntity();
    }
}
