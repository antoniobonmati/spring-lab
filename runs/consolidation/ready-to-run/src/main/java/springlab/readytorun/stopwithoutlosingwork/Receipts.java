package springlab.readytorun.stopwithoutlosingwork;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class Receipts {

    private final RestClient printer;

    Receipts(@Value("${printer.url}") String url) {
        this.printer = RestClient.create(url);
    }

    /** Takes as long as the printer takes to answer. */
    public void write(String order) {
        var receipt = printer.post()
                .uri("/print")
                .body(order)
                .retrieve()
                .body(String.class);
        try {
            Files.writeString(Path.of("receipt.txt"), receipt);
        } catch (IOException failed) {
            throw new UncheckedIOException(failed);
        }
    }
}
