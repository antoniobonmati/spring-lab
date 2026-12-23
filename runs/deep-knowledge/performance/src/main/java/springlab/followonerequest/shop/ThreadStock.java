package springlab.followonerequest.shop;

import java.util.concurrent.CompletableFuture;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.task.AsyncTaskExecutor;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class ThreadStock implements Stock {

    private final RestClient http;
    private final AsyncTaskExecutor executor;

    ThreadStock(RestClient.Builder builder, @Value("${stock.url}") String url,
            AsyncTaskExecutor applicationTaskExecutor) {
        this.http = builder.baseUrl(url).build();
        this.executor = applicationTaskExecutor;
    }

    @Override
    public int count() {
        return CompletableFuture.supplyAsync(
                        () -> http.get().uri("/stock").retrieve().body(Integer.class), executor)
                .join();
    }
}
