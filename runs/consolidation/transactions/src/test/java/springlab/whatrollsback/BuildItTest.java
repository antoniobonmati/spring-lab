package springlab.whatrollsback;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import org.junit.jupiter.api.Test;
import org.springframework.boot.builder.SpringApplicationBuilder;
import springlab.transactions.Database;
import springlab.whatrollsback.buildit.StockApp;

/** Proves that the "Now build it" solution does what "You are done when" says. */
class BuildItTest {

    @Test
    void anOrderForASoldOutProductAnswers409AndSavesNothing() throws Exception {
        Database database = Database.empty();
        try (var app = new SpringApplicationBuilder(StockApp.class)
                        .run(database.settings("whatrollsback/buildit"));
                var http = HttpClient.newHttpClient()) {
            var response = http.send(
                    HttpRequest.newBuilder(URI.create("http://127.0.0.1:"
                                    + app.getEnvironment().getProperty("local.server.port")
                                    + "/orders?product=Mug"))
                            .POST(HttpRequest.BodyPublishers.noBody())
                            .build(),
                    HttpResponse.BodyHandlers.discarding());

            assertThat(response.statusCode()).isEqualTo(409);
            assertThat(WhatRollsBackTest.orders(database)).isEmpty();
        }
    }
}
